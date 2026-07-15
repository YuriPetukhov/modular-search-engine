package de.yuripetukhov.search.plugins.index.hash;

import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;

public final class HashInvertedIndexPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                InvertedIndexAlgorithm.class,
                "hash-inverted-index",
                resolver -> new HashInvertedIndexAlgorithm()
        );
    }
}
