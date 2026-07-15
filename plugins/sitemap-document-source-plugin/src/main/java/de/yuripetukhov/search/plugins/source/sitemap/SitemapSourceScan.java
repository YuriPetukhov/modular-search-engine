package de.yuripetukhov.search.plugins.source.sitemap;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocument;
import de.yuripetukhov.search.api.source.SourceDocumentItem;
import de.yuripetukhov.search.api.source.SourceErrorItem;
import de.yuripetukhov.search.api.source.SourceScanError;
import de.yuripetukhov.search.api.source.SourceScanItem;
import de.yuripetukhov.search.spi.source.SourceScan;

import java.net.URI;
import java.net.http.HttpClient;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;

final class SitemapSourceScan implements SourceScan {

    private final SourceDescriptor descriptor;
    private final SitemapSourceSettings settings;
    private final SitemapHttpFetcher fetcher;
    private final SitemapXmlParser xmlParser = new SitemapXmlParser();
    private final SitemapHtmlDocumentParser htmlParser =
            new SitemapHtmlDocumentParser();
    private final Deque<URI> pendingSitemaps = new ArrayDeque<>();
    private final Deque<SitemapEntry> pendingPages = new ArrayDeque<>();
    private final Deque<SourceScanError> pendingErrors =
            new ArrayDeque<>();
    private final Set<URI> seenSitemaps = new LinkedHashSet<>();
    private final Set<URI> seenPages = new LinkedHashSet<>();

    private SourceScanItem nextItem;
    private boolean finished;
    private boolean closed;
    private int processedPages;

    SitemapSourceScan(
            SourceDescriptor descriptor,
            SitemapSourceSettings settings,
            HttpClient httpClient
    ) {
        this.descriptor = Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );
        this.settings = Objects.requireNonNull(
                settings,
                "Sitemap source settings must not be null"
        );
        this.fetcher = new SitemapHttpFetcher(
                Objects.requireNonNull(
                        httpClient,
                        "HTTP client must not be null"
                ),
                settings
        );

        enqueueSitemap(settings.sitemapUri(), "root sitemap");
    }

    @Override
    public boolean hasNext() {
        ensureOpen();
        prepareNext();
        return nextItem != null;
    }

    @Override
    public SourceScanItem next() {
        ensureOpen();
        prepareNext();

        if (nextItem == null) {
            throw new NoSuchElementException(
                    "No more sitemap source items"
            );
        }

        SourceScanItem current = nextItem;
        nextItem = null;
        return current;
    }

    @Override
    public void close() {
        closed = true;
        pendingSitemaps.clear();
        pendingPages.clear();
        pendingErrors.clear();
        nextItem = null;
    }

    private void prepareNext() {
        if (nextItem != null || finished) {
            return;
        }

        while (nextItem == null && !finished) {
            if (!pendingErrors.isEmpty()) {
                nextItem = new SourceErrorItem(
                        pendingErrors.removeFirst()
                );
                return;
            }

            if (!pendingPages.isEmpty()
                    && processedPages < settings.maxPages()) {
                SitemapEntry entry = pendingPages.removeFirst();
                processedPages++;
                nextItem = fetchPage(entry);
                return;
            }

            if (!pendingSitemaps.isEmpty()) {
                loadSitemap(pendingSitemaps.removeFirst());
                continue;
            }

            finished = true;
        }
    }

    private void loadSitemap(URI sitemapUri) {
        try {
            SitemapHttpResponse response =
                    fetcher.fetchSitemap(sitemapUri);
            SitemapParseResult result = xmlParser.parse(
                    response.body(),
                    response.uri()
            );

            for (URI childSitemap : result.childSitemaps()) {
                enqueueSitemap(
                        childSitemap,
                        "child sitemap of " + sitemapUri
                );
            }

            for (SitemapEntry page : result.pages()) {
                enqueuePage(page);
            }
        } catch (RuntimeException exception) {
            pendingErrors.addLast(error(
                    sitemapUri.toString(),
                    exception
            ));
        }
    }

    private SourceScanItem fetchPage(SitemapEntry entry) {
        try {
            SitemapHttpResponse response =
                    fetcher.fetchPage(entry.uri());
            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("text/html");

            if (!isHtml(contentType)) {
                throw new IllegalArgumentException(
                        "Unsupported page content type: "
                                + contentType
                );
            }

            ParsedHtmlDocument parsed = htmlParser.parse(
                    response.body(),
                    response.uri(),
                    settings
            );
            String etag = response.headers()
                    .firstValue("ETag")
                    .orElse("");
            String httpLastModified = response.headers()
                    .firstValue("Last-Modified")
                    .orElse("");
            Instant modifiedAt = parseHttpLastModified(
                    httpLastModified
            );

            if (modifiedAt == null) {
                modifiedAt = entry.modifiedAt();
            }

            String version = firstNonBlank(
                    etag,
                    httpLastModified,
                    entry.rawLastModified(),
                    sha256(response.body())
            );

            Map<String, String> metadata = new LinkedHashMap<>();
            metadata.put(
                    "source.sitemap",
                    settings.sitemapUri().toString()
            );
            metadata.put(
                    "source.url",
                    response.uri().toString()
            );
            metadata.put(
                    "http.status",
                    Integer.toString(response.statusCode())
            );

            if (!etag.isBlank()) {
                metadata.put("http.etag", etag);
            }
            if (!httpLastModified.isBlank()) {
                metadata.put(
                        "http.last-modified",
                        httpLastModified
                );
            }
            if (!entry.rawLastModified().isBlank()) {
                metadata.put(
                        "sitemap.lastmod",
                        entry.rawLastModified()
                );
            }

            return new SourceDocumentItem(
                    new SourceDocument(
                            descriptor.sourceId(),
                            response.uri().toString(),
                            response.uri(),
                            parsed.title(),
                            parsed.content(),
                            mediaType(contentType),
                            modifiedAt,
                            version,
                            metadata
                    )
            );
        } catch (RuntimeException exception) {
            return new SourceErrorItem(error(
                    entry.uri().toString(),
                    exception
            ));
        }
    }

    private void enqueueSitemap(
            URI uri,
            String reference
    ) {
        URI normalized = normalizedHttpUri(uri);

        if (normalized == null) {
            pendingErrors.addLast(new SourceScanError(
                    descriptor.sourceId(),
                    reference,
                    "Sitemap URL must use HTTP or HTTPS: " + uri
            ));
            return;
        }

        if (!settings.isAllowed(normalized)) {
            pendingErrors.addLast(new SourceScanError(
                    descriptor.sourceId(),
                    reference,
                    "Sitemap host is not allowed: " + normalized
            ));
            return;
        }

        if (seenSitemaps.contains(normalized)) {
            return;
        }

        if (seenSitemaps.size() >= settings.maxSitemaps()) {
            pendingErrors.addLast(new SourceScanError(
                    descriptor.sourceId(),
                    reference,
                    "Maximum sitemap count reached: "
                            + settings.maxSitemaps()
            ));
            return;
        }

        seenSitemaps.add(normalized);
        pendingSitemaps.addLast(normalized);
    }

    private void enqueuePage(SitemapEntry entry) {
        URI normalized = normalizedHttpUri(entry.uri());

        if (normalized == null
                || !settings.acceptsPage(normalized)
                || seenPages.size() >= settings.maxPages()
                || !seenPages.add(normalized)) {
            return;
        }

        pendingPages.addLast(new SitemapEntry(
                normalized,
                entry.modifiedAt(),
                entry.rawLastModified()
        ));
    }

    private URI normalizedHttpUri(URI uri) {
        if (uri == null || uri.getScheme() == null) {
            return null;
        }

        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme)
                && !"https".equalsIgnoreCase(scheme)) {
            return null;
        }

        try {
            return new URI(
                    scheme.toLowerCase(),
                    null,
                    uri.getHost(),
                    uri.getPort(),
                    uri.getPath(),
                    uri.getQuery(),
                    null
            ).normalize();
        } catch (Exception exception) {
            return null;
        }
    }

    private boolean isHtml(String contentType) {
        String normalized = mediaType(contentType);
        return "text/html".equals(normalized)
                || "application/xhtml+xml".equals(normalized);
    }

    private String mediaType(String contentType) {
        int separator = contentType.indexOf(';');
        String value = separator < 0
                ? contentType
                : contentType.substring(0, separator);
        return value.trim().toLowerCase();
    }

    private Instant parseHttpLastModified(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return OffsetDateTime.parse(
                    value,
                    DateTimeFormatter.RFC_1123_DATE_TIME
            ).toInstant();
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private String sha256(byte[] body) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(body));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is not available",
                    exception
            );
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }

        return "";
    }

    private SourceScanError error(
            String reference,
            RuntimeException exception
    ) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        }

        return new SourceScanError(
                descriptor.sourceId(),
                reference,
                message
        );
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException(
                    "Sitemap source scan is closed"
            );
        }
    }
}
