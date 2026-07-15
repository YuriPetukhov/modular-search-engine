package de.yuripetukhov.search.plugins.source.tsv;

import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;

public final class TsvDocumentSourcePlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                DocumentSourceProvider.class,
                TsvDocumentSourceProvider.TYPE_ID,
                ignored -> new TsvDocumentSourceProvider()
        );
    }
}
