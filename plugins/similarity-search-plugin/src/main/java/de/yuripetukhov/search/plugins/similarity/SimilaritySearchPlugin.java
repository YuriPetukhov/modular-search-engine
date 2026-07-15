package de.yuripetukhov.search.plugins.similarity;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.DocumentSimilarityAlgorithm;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SimilaritySearchPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                DocumentSimilarityAlgorithm.class,
                SimilaritySearchAlgorithmIds.SIMHASH,
                ignored -> new SimHashDocumentSimilarityAlgorithm()
        );
        registrar.register(
                DocumentSimilarityAlgorithm.class,
                SimilaritySearchAlgorithmIds.JACCARD,
                ignored -> new JaccardTokenSimilarityAlgorithm()
        );
        registrar.register(
                SimilaritySearchService.class,
                SimilaritySearchAlgorithmIds.SERVICE,
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeSettings.class,
                            RuntimeComponents.RUNTIME_SETTINGS_ID
                    );

                    Map<String, DocumentSimilarityAlgorithm> algorithms =
                            new LinkedHashMap<>();
                    for (String algorithmId : algorithmIds(settings)) {
                        algorithms.put(
                                algorithmId,
                                resolver.resolve(
                                        DocumentSimilarityAlgorithm.class,
                                        algorithmId
                                )
                        );
                    }

                    return new BasicSimilaritySearchService(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys.SEARCH_SERVICE
                                    )
                            ),
                            algorithms,
                            settings.optional(
                                    RuntimeSettingKeys
                                            .SIMILARITY_SEARCH_DEFAULT_ALGORITHM,
                                    SimilaritySearchAlgorithmIds.SIMHASH
                            )
                    );
                }
        );
    }

    private String[] algorithmIds(RuntimeSettings settings) {
        return settings.optional(
                        RuntimeSettingKeys.SIMILARITY_SEARCH_ALGORITHMS,
                        SimilaritySearchAlgorithmIds.DEFAULT_ALGORITHMS
                )
                .split(",");
    }
}
