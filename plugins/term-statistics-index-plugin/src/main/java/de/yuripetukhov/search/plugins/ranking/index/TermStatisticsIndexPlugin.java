package de.yuripetukhov.search.plugins.ranking.index;

import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;

public final class TermStatisticsIndexPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                TermStatisticsIndexAlgorithm.class,
                "term-statistics-index",
                resolver -> new InMemoryTermStatisticsIndexAlgorithm()
        );
    }
}
