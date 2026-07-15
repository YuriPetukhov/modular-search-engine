package de.yuripetukhov.search.plugins.source.sitemap;

import de.yuripetukhov.search.api.source.SourceDescriptor;

import java.net.URI;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

record SitemapSourceSettings(
        URI sitemapUri,
        Set<String> allowedHosts,
        int maxPages,
        int maxSitemaps,
        int maxPageBytes,
        int maxSitemapBytes,
        Duration requestTimeout,
        String userAgent,
        String contentSelector,
        String removeSelectors,
        Pattern includeUrlPattern,
        Pattern excludeUrlPattern
) {

    private static final int DEFAULT_MAX_PAGES = 10_000;
    private static final int DEFAULT_MAX_SITEMAPS = 100;
    private static final int DEFAULT_MAX_PAGE_BYTES = 5 * 1024 * 1024;
    private static final int DEFAULT_MAX_SITEMAP_BYTES = 10 * 1024 * 1024;
    private static final int DEFAULT_TIMEOUT_SECONDS = 15;
    private static final String DEFAULT_USER_AGENT =
            "ModularSearchEngine/1.0";
    private static final String DEFAULT_REMOVE_SELECTORS =
            "script,style,noscript,template,svg";

    static SitemapSourceSettings from(
            SourceDescriptor descriptor
    ) {
        URI sitemapUri = parseHttpUri(
                descriptor.requiredProperty("url"),
                "Sitemap URL"
        );

        Set<String> allowedHosts = allowedHosts(
                descriptor.optionalProperty(
                        "allowed-hosts",
                        sitemapUri.getHost()
                )
        );

        if (!allowedHosts.contains(
                sitemapUri.getHost().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException(
                    "Sitemap host must be included in allowed-hosts: "
                            + sitemapUri.getHost()
            );
        }

        return new SitemapSourceSettings(
                sitemapUri,
                allowedHosts,
                positiveInt(
                        descriptor,
                        "max-pages",
                        DEFAULT_MAX_PAGES
                ),
                positiveInt(
                        descriptor,
                        "max-sitemaps",
                        DEFAULT_MAX_SITEMAPS
                ),
                positiveInt(
                        descriptor,
                        "max-page-bytes",
                        DEFAULT_MAX_PAGE_BYTES
                ),
                positiveInt(
                        descriptor,
                        "max-sitemap-bytes",
                        DEFAULT_MAX_SITEMAP_BYTES
                ),
                Duration.ofSeconds(positiveInt(
                        descriptor,
                        "request-timeout-seconds",
                        DEFAULT_TIMEOUT_SECONDS
                )),
                nonBlank(
                        descriptor.optionalProperty(
                                "user-agent",
                                DEFAULT_USER_AGENT
                        ),
                        "Sitemap user-agent"
                ),
                descriptor.optionalProperty(
                        "content-selector",
                        ""
                ).trim(),
                descriptor.optionalProperty(
                        "remove-selectors",
                        DEFAULT_REMOVE_SELECTORS
                ).trim(),
                optionalPattern(
                        descriptor.optionalProperty(
                                "include-url-regex",
                                ""
                        ),
                        "include-url-regex"
                ),
                optionalPattern(
                        descriptor.optionalProperty(
                                "exclude-url-regex",
                                ""
                        ),
                        "exclude-url-regex"
                )
        );
    }

    boolean isAllowed(URI uri) {
        if (uri == null || uri.getHost() == null) {
            return false;
        }

        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme)
                && !"https".equalsIgnoreCase(scheme)) {
            return false;
        }

        return allowedHosts.contains(
                uri.getHost().toLowerCase(Locale.ROOT)
        );
    }

    boolean acceptsPage(URI uri) {
        if (!isAllowed(uri)) {
            return false;
        }

        String value = uri.toString();

        if (includeUrlPattern != null
                && !includeUrlPattern.matcher(value).find()) {
            return false;
        }

        return excludeUrlPattern == null
                || !excludeUrlPattern.matcher(value).find();
    }

    private static URI parseHttpUri(
            String value,
            String fieldName
    ) {
        try {
            URI uri = URI.create(value.trim()).normalize();

            if (uri.getHost() == null
                    || (!"http".equalsIgnoreCase(uri.getScheme())
                    && !"https".equalsIgnoreCase(uri.getScheme()))) {
                throw new IllegalArgumentException(
                        fieldName + " must be an absolute HTTP(S) URL: "
                                + value
                );
            }

            return uri;
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Invalid " + fieldName + ": " + value,
                    exception
            );
        }
    }

    private static Set<String> allowedHosts(String value) {
        Set<String> result = new LinkedHashSet<>();

        for (String token : value.split(",")) {
            String host = token.trim().toLowerCase(Locale.ROOT);

            if (!host.isEmpty()) {
                result.add(host);
            }
        }

        if (result.isEmpty()) {
            throw new IllegalArgumentException(
                    "allowed-hosts must contain at least one host"
            );
        }

        return Set.copyOf(result);
    }

    private static int positiveInt(
            SourceDescriptor descriptor,
            String key,
            int defaultValue
    ) {
        String value = descriptor.optionalProperty(
                key,
                Integer.toString(defaultValue)
        );

        try {
            int parsed = Integer.parseInt(value);

            if (parsed <= 0) {
                throw new IllegalArgumentException(
                        "Source property must be positive: "
                                + descriptor.sourceId()
                                + "."
                                + key
                                + "="
                                + value
                );
            }

            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Source property must be an integer: "
                            + descriptor.sourceId()
                            + "."
                            + key
                            + "="
                            + value,
                    exception
            );
        }
    }

    private static Pattern optionalPattern(
            String value,
            String propertyName
    ) {
        String normalized = value.trim();

        if (normalized.isEmpty()) {
            return null;
        }

        try {
            return Pattern.compile(normalized);
        } catch (PatternSyntaxException exception) {
            throw new IllegalArgumentException(
                    "Invalid " + propertyName + ": " + value,
                    exception
            );
        }
    }

    private static String nonBlank(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return value.trim();
    }
}
