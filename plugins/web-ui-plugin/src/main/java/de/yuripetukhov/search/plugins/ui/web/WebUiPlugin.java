package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugin.management.api.PluginManagementComponents;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.application.ApplicationEntrypoint;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;
import de.yuripetukhov.search.spi.vector.VectorSearchService;
import de.yuripetukhov.search.spi.source.SourceComponents;
import de.yuripetukhov.search.spi.source.SourceSyncService;

public final class WebUiPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                ApplicationEntrypoint.class,
                "web",
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeSettings.class,
                            RuntimeComponents.RUNTIME_SETTINGS_ID
                    );
                    SearchService searchService = resolver.resolve(
                            SearchService.class,
                            bindings.requiredId(
                                    RuntimeBindingKeys.SEARCH_SERVICE
                            )
                    );
                    PluginCatalog pluginCatalog = resolver.resolve(
                            PluginCatalog.class,
                            PluginManagementComponents.PLUGIN_CATALOG_ID
                    );
                    SourceSyncService sourceSyncService = resolver.resolve(
                            SourceSyncService.class,
                            SourceComponents.SOURCE_SYNC_SERVICE_ID
                    );
                    ExactSearchService exactSearchService = resolver.resolve(
                            ExactSearchService.class,
                            settings.optional(
                                    de.yuripetukhov.search.runtime.RuntimeSettingKeys
                                            .EXACT_SEARCH_SERVICE,
                                    "basic-exact-search"
                            )
                    );
                    MultiPatternSearchService multiPatternSearchService =
                            resolver.resolve(
                                    MultiPatternSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .MULTI_PATTERN_SEARCH_SERVICE,
                                            "basic-multi-pattern-search"
                                    )
                            );
                    ContextSearchService contextSearchService =
                            resolver.resolve(
                                    ContextSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .CONTEXT_SEARCH_SERVICE,
                                            "basic-context-search"
                                    )
                            );
                    SimilaritySearchService similaritySearchService =
                            resolver.resolve(
                                    SimilaritySearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .SIMILARITY_SEARCH_SERVICE,
                                            "basic-similarity-search"
                                    )
                            );
                    CorpusStatisticsService corpusStatisticsService =
                            resolver.resolve(
                                    CorpusStatisticsService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .CORPUS_STATISTICS_SERVICE,
                                            "basic-corpus-statistics"
                                    )
                            );
                    VectorSearchService vectorSearchService =
                            resolver.resolve(
                                    VectorSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .VECTOR_SEARCH_SERVICE,
                                            "basic-vector-search"
                                    )
                            );

                    return new WebApplication(
                            searchService,
                            exactSearchService,
                            multiPatternSearchService,
                            contextSearchService,
                            similaritySearchService,
                            corpusStatisticsService,
                            vectorSearchService,
                            sourceSyncService,
                            pluginCatalog,
                            bindings,
                            settings,
                            WebConfiguration.from(settings)
                    );
                }
        );
    }
}
