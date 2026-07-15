package de.yuripetukhov.search.plugins.topk.heap;

import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;

public final class BoundedPriorityQueueTopKPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                TopKAlgorithm.class,
                "bounded-priority-queue",
                resolver -> new BoundedPriorityQueueTopKAlgorithm()
        );
    }
}
