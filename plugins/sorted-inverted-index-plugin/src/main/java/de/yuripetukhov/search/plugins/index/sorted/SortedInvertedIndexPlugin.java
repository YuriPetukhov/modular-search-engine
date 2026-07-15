package de.yuripetukhov.search.plugins.index.sorted;

import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;

public final class SortedInvertedIndexPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                InvertedIndexAlgorithm.class,
                "sorted-inverted-index",
                resolver -> new SortedInvertedIndexAlgorithm()
        );
    }
}
