package de.yuripetukhov.search.plugins.source.sitemap;

import java.net.URI;
import java.time.Instant;

record SitemapEntry(
        URI uri,
        Instant modifiedAt,
        String rawLastModified
) {
}
