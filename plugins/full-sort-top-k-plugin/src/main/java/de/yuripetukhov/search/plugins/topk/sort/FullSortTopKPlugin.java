package de.yuripetukhov.search.plugins.topk.sort;

import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;

public final class FullSortTopKPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                TopKAlgorithm.class,
                "full-sort",
                resolver -> new FullSortTopKAlgorithm()
        );
    }
}
