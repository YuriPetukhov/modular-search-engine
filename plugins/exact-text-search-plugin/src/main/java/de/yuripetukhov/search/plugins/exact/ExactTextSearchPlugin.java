package de.yuripetukhov.search.plugins.exact;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ExactTextSearchPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                ExactTextSearchAlgorithm.class,
                ExactSearchAlgorithmIds.NAIVE,
                ignored -> new NaiveExactTextSearchAlgorithm()
        );
        registrar.register(
                ExactTextSearchAlgorithm.class,
                ExactSearchAlgorithmIds.BOYER_MOORE,
                ignored -> new BoyerMooreExactTextSearchAlgorithm()
        );
        registrar.register(
                ExactSearchService.class,
                ExactSearchAlgorithmIds.SERVICE,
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

                    return new BasicExactSearchService(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys.SEARCH_SERVICE
                                    )
                            ),
                            algorithms,
                            settings.optional(
                                    RuntimeSettingKeys
                                            .EXACT_SEARCH_DEFAULT_ALGORITHM,
                                    ExactSearchAlgorithmIds.BOYER_MOORE
                            )
                    );
                }
        );
    }

    private String[] algorithmIds(RuntimeSettings settings) {
        return settings.optional(
                        RuntimeSettingKeys.EXACT_SEARCH_ALGORITHMS,
                        ExactSearchAlgorithmIds.DEFAULT_ALGORITHMS
                )
                .split(",");
    }
}
