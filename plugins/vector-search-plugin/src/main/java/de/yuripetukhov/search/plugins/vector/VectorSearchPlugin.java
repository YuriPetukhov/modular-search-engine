package de.yuripetukhov.search.plugins.vector;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.vector.DocumentVectorSearchAlgorithm;
import de.yuripetukhov.search.spi.vector.VectorSearchService;

import java.util.LinkedHashMap;
import java.util.Map;

public final class VectorSearchPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                DocumentVectorSearchAlgorithm.class,
                VectorSearchAlgorithmIds.HASHING,
                ignored -> new HashingVectorSearchAlgorithm()
        );
        registrar.register(
                DocumentVectorSearchAlgorithm.class,
                VectorSearchAlgorithmIds.TF_IDF,
                ignored -> new TfidfVectorSearchAlgorithm()
        );
        registrar.register(
                VectorSearchService.class,
                VectorSearchAlgorithmIds.SERVICE,
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeSettings.class,
                            RuntimeComponents.RUNTIME_SETTINGS_ID
                    );

                    Map<String, DocumentVectorSearchAlgorithm> algorithms =
                            new LinkedHashMap<>();
                    for (String algorithmId : algorithmIds(settings)) {
                        algorithms.put(
                                algorithmId,
                                resolver.resolve(
                                        DocumentVectorSearchAlgorithm.class,
                                        algorithmId
                                )
                        );
                    }

                    return new BasicVectorSearchService(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys.SEARCH_SERVICE
                                    )
                            ),
                            algorithms,
                            settings.optional(
                                    RuntimeSettingKeys
                                            .VECTOR_SEARCH_DEFAULT_ALGORITHM,
                                    VectorSearchAlgorithmIds.HASHING
                            )
                    );
                }
        );
    }

    private String[] algorithmIds(RuntimeSettings settings) {
        return settings.optional(
                        RuntimeSettingKeys.VECTOR_SEARCH_ALGORITHMS,
                        VectorSearchAlgorithmIds.DEFAULT_ALGORITHMS
                )
                .split(",");
    }
}
