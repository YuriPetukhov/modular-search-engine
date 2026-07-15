package de.yuripetukhov.search.plugins.search.service;

import de.yuripetukhov.search.core.service.BasicSearchServiceFactory;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.storage.SearchStateStore;

public final class BasicSearchServicePlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                SearchService.class,
                "basic-search",
                resolver -> {
                    ComponentBindings bindings =
                            resolver.resolve(
                                    ComponentBindings.class,
                                    RuntimeComponents
                                            .COMPONENT_BINDINGS_ID
                            );

                    RuntimeSettings settings =
                            resolver.resolve(
                                    RuntimeSettings.class,
                                    RuntimeComponents
                                            .RUNTIME_SETTINGS_ID
                            );

                    return new BasicSearchServiceFactory().create(
                            resolver.resolve(
                                    TextAnalysisService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .TEXT_ANALYSIS_SERVICE
                                    )
                            ),
                            resolver.resolve(
                                    BatchIndexingAlgorithm.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .BATCH_INDEXING_ALGORITHM
                                    )
                            ),
                            resolver.resolve(
                                    InvertedIndexAlgorithm.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .INVERTED_INDEX_ALGORITHM
                                    )
                            ),
                            resolver.resolve(
                                    TermStatisticsIndexAlgorithm.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .TERM_STATISTICS_INDEX_ALGORITHM
                                    )
                            ),
                            resolver.resolve(
                                    RankingAlgorithm.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .RANKING_ALGORITHM
                                    )
                            ),
                            resolver.resolve(
                                    TopKAlgorithm.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .TOP_K_ALGORITHM
                                    )
                            ),
                            resolver.resolve(
                                    SearchStateStore.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .SEARCH_STATE_STORE
                                    )
                            ),
                            settings.booleanValue(
                                    RuntimeSettingKeys
                                            .STORAGE_LOAD_ON_START,
                                    true
                            ),
                            settings.booleanValue(
                                    RuntimeSettingKeys
                                            .STORAGE_AUTO_SAVE,
                                    false
                            )
                    );
                }
        );
    }
}
