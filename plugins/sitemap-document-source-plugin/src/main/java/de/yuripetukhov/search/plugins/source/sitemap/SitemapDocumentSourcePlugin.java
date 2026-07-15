package de.yuripetukhov.search.plugins.source.sitemap;

import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;

public final class SitemapDocumentSourcePlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                DocumentSourceProvider.class,
                SitemapDocumentSourceProvider.TYPE_ID,
                ignored -> new SitemapDocumentSourceProvider()
        );
    }
}
