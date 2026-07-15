package de.yuripetukhov.search.plugins.source.sitemap;

import java.net.URI;
import java.net.http.HttpHeaders;

record SitemapHttpResponse(
        URI uri,
        int statusCode,
        HttpHeaders headers,
        byte[] body
) {
}
