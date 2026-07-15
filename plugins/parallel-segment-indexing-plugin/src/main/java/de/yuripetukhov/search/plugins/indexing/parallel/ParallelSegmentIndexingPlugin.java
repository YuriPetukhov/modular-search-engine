package de.yuripetukhov.search.plugins.indexing.parallel;

import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;

public final class ParallelSegmentIndexingPlugin
        implements Plugin {

    private static final int DEFAULT_MAX_THREADS = 8;

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                BatchIndexingAlgorithm.class,
                "parallel-segments",
                resolver -> new ParallelSegmentBatchIndexingAlgorithm(
                        maxThreads(
                                resolver.resolve(
                                        RuntimeSettings.class,
                                        RuntimeComponents
                                                .RUNTIME_SETTINGS
                                                .id()
                                )
                        )
                )
        );
    }

    private int maxThreads(RuntimeSettings settings) {
        String value = settings.optional(
                RuntimeSettingKeys.INDEXING_EXECUTOR_MAX_THREADS,
                Integer.toString(DEFAULT_MAX_THREADS)
        );

        try {
            int parsed = Integer.parseInt(value);

            if (parsed <= 0) {
                throw new IllegalStateException(
                        "Runtime setting must be positive: "
                                + RuntimeSettingKeys
                                .INDEXING_EXECUTOR_MAX_THREADS
                                + "="
                                + value
                );
            }

            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    "Runtime setting must be an integer: "
                            + RuntimeSettingKeys
                            .INDEXING_EXECUTOR_MAX_THREADS
                            + "="
                            + value,
                    exception
            );
        }
    }
}
