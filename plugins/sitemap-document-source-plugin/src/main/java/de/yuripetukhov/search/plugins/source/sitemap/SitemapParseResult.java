package de.yuripetukhov.search.plugins.source.sitemap;

import java.net.URI;
import java.util.List;

record SitemapParseResult(
        List<SitemapEntry> pages,
        List<URI> childSitemaps
) {

    SitemapParseResult {
        pages = List.copyOf(pages);
        childSitemaps = List.copyOf(childSitemaps);
    }
}
