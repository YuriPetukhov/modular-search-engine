package de.yuripetukhov.search.plugins.context;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ContextSearchPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                ContextSearchService.class,
                ContextSearchAlgorithmIds.SERVICE,
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeSettings.class,
                            RuntimeComponents.RUNTIME_SETTINGS_ID
                    );

                    Map<String, ExactTextSearchAlgorithm> algorithms =
                            new LinkedHashMap<>();
                    for (String algorithmId : algorithmIds(settings)) {
                        algorithms.put(
                                algorithmId,
                                resolver.resolve(
                                        ExactTextSearchAlgorithm.class,
                                        algorithmId
                                )
                        );
                    }

                    return new BasicContextSearchService(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys.SEARCH_SERVICE
                                    )
                            ),
                            algorithms,
                            defaultAlgorithmId(settings)
                    );
                }
        );
    }

    private String[] algorithmIds(RuntimeSettings settings) {
        String fallback = settings.optional(
                RuntimeSettingKeys.EXACT_SEARCH_ALGORITHMS,
                ContextSearchAlgorithmIds.DEFAULT_ALGORITHMS
        );

        return settings.optional(
                        RuntimeSettingKeys.CONTEXT_SEARCH_ALGORITHMS,
                        fallback
                )
                .split(",");
    }

    private String defaultAlgorithmId(RuntimeSettings settings) {
        String fallback = settings.optional(
                RuntimeSettingKeys.EXACT_SEARCH_DEFAULT_ALGORITHM,
                ContextSearchAlgorithmIds.BOYER_MOORE
        );

        return settings.optional(
                RuntimeSettingKeys.CONTEXT_SEARCH_DEFAULT_ALGORITHM,
                fallback
        );
    }
}
