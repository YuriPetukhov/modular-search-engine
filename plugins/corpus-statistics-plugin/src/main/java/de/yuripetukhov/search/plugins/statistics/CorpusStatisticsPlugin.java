package de.yuripetukhov.search.plugins.statistics;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsAlgorithm;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CorpusStatisticsPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                CorpusStatisticsAlgorithm.class,
                CorpusStatisticsAlgorithmIds.EXACT,
                ignored -> new ExactCorpusStatisticsAlgorithm()
        );
        registrar.register(
                CorpusStatisticsAlgorithm.class,
                CorpusStatisticsAlgorithmIds.SKETCH,
                ignored -> new SketchCorpusStatisticsAlgorithm()
        );
        registrar.register(
                CorpusStatisticsService.class,
                CorpusStatisticsAlgorithmIds.SERVICE,
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeSettings.class,
                            RuntimeComponents.RUNTIME_SETTINGS_ID
                    );

                    Map<String, CorpusStatisticsAlgorithm> algorithms =
                            new LinkedHashMap<>();
                    for (String algorithmId : algorithmIds(settings)) {
                        algorithms.put(
                                algorithmId,
                                resolver.resolve(
                                        CorpusStatisticsAlgorithm.class,
                                        algorithmId
                                )
                        );
                    }

                    return new BasicCorpusStatisticsService(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys.SEARCH_SERVICE
                                    )
                            ),
                            algorithms,
                            settings.optional(
                                    RuntimeSettingKeys
                                            .CORPUS_STATISTICS_DEFAULT_ALGORITHM,
                                    CorpusStatisticsAlgorithmIds.EXACT
                            )
                    );
                }
        );
    }

    private String[] algorithmIds(RuntimeSettings settings) {
        return settings.optional(
                        RuntimeSettingKeys.CORPUS_STATISTICS_ALGORITHMS,
                        CorpusStatisticsAlgorithmIds.DEFAULT_ALGORITHMS
                )
                .split(",");
    }
}
