package de.yuripetukhov.search.plugins.source.sitemap;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.Objects;
import java.util.zip.GZIPInputStream;

final class SitemapHttpFetcher {

    private final HttpClient httpClient;
    private final SitemapSourceSettings settings;

    SitemapHttpFetcher(
            HttpClient httpClient,
            SitemapSourceSettings settings
    ) {
        this.httpClient = Objects.requireNonNull(
                httpClient,
                "HTTP client must not be null"
        );
        this.settings = Objects.requireNonNull(
                settings,
                "Sitemap settings must not be null"
        );
    }

    SitemapHttpResponse fetchSitemap(URI uri) {
        return fetch(
                uri,
                settings.maxSitemapBytes(),
                "application/xml,text/xml,application/gzip,*/*;q=0.1"
        );
    }

    SitemapHttpResponse fetchPage(URI uri) {
        return fetch(
                uri,
                settings.maxPageBytes(),
                "text/html,application/xhtml+xml;q=0.9,*/*;q=0.1"
        );
    }

    private SitemapHttpResponse fetch(
            URI uri,
            int maxBytes,
            String accept
    ) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(settings.requestTimeout())
                .header("User-Agent", settings.userAgent())
                .header("Accept", accept)
                .header("Accept-Encoding", "gzip")
                .GET()
                .build();

        try {
            HttpResponse<InputStream> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );

            URI finalUri = response.uri().normalize();

            if (!settings.isAllowed(finalUri)) {
                closeQuietly(response.body());
                throw new IllegalStateException(
                        "HTTP redirect left allowed hosts: "
                                + uri
                                + " -> "
                                + finalUri
                );
            }

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                closeQuietly(response.body());
                throw new IllegalStateException(
                        "HTTP "
                                + response.statusCode()
                                + " for "
                                + finalUri
                );
            }

            try (InputStream rawBody = response.body();
                 InputStream body = decompressed(
                         rawBody,
                         finalUri,
                         response.headers()
                                 .firstValue("Content-Encoding")
                                 .orElse(""),
                         response.headers()
                                 .firstValue("Content-Type")
                                 .orElse("")
                 )) {
                return new SitemapHttpResponse(
                        finalUri,
                        response.statusCode(),
                        response.headers(),
                        readLimited(body, maxBytes, finalUri)
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "HTTP request was interrupted: " + uri,
                    exception
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to fetch URL: " + uri,
                    exception
            );
        }
    }

    private InputStream decompressed(
            InputStream input,
            URI uri,
            String contentEncoding,
            String contentType
    ) throws IOException {
        String normalizedEncoding = contentEncoding
                .toLowerCase(Locale.ROOT);
        String normalizedType = contentType
                .toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null
                ? ""
                : uri.getPath().toLowerCase(Locale.ROOT);

        if (normalizedEncoding.contains("gzip")
                || normalizedType.contains("gzip")
                || path.endsWith(".gz")) {
            return new GZIPInputStream(input);
        }

        return input;
    }

    private byte[] readLimited(
            InputStream input,
            int maxBytes,
            URI uri
    ) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(
                Math.min(maxBytes, 64 * 1024)
        );
        byte[] buffer = new byte[8 * 1024];
        int total = 0;
        int read;

        while ((read = input.read(buffer)) >= 0) {
            total += read;

            if (total > maxBytes) {
                throw new IllegalStateException(
                        "Response exceeds configured byte limit ("
                                + maxBytes
                                + "): "
                                + uri
                );
            }

            output.write(buffer, 0, read);
        }

        return output.toByteArray();
    }

    private void closeQuietly(InputStream input) {
        try {
            input.close();
        } catch (IOException ignored) {

        }
    }
}
