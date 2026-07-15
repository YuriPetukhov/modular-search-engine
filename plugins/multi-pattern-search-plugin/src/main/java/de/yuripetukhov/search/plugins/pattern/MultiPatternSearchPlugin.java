package de.yuripetukhov.search.plugins.pattern;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternTextSearchAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MultiPatternSearchPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                MultiPatternTextSearchAlgorithm.class,
                MultiPatternSearchAlgorithmIds.NAIVE,
                ignored -> new NaiveMultiPatternTextSearchAlgorithm()
        );
        registrar.register(
                MultiPatternTextSearchAlgorithm.class,
                MultiPatternSearchAlgorithmIds.AHO_CORASICK,
                ignored -> new AhoCorasickMultiPatternTextSearchAlgorithm()
        );
        registrar.register(
                MultiPatternSearchService.class,
                MultiPatternSearchAlgorithmIds.SERVICE,
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );
                    RuntimeSettings settings = resolver.resolve(
                            RuntimeSettings.class,
                            RuntimeComponents.RUNTIME_SETTINGS_ID
                    );

                    Map<String, MultiPatternTextSearchAlgorithm> algorithms =
                            new LinkedHashMap<>();
                    for (String algorithmId : algorithmIds(settings)) {
                        algorithms.put(
                                algorithmId,
                                resolver.resolve(
                                        MultiPatternTextSearchAlgorithm.class,
                                        algorithmId
                                )
                        );
                    }

                    return new BasicMultiPatternSearchService(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys.SEARCH_SERVICE
                                    )
                            ),
                            algorithms,
                            settings.optional(
                                    RuntimeSettingKeys
                                            .MULTI_PATTERN_SEARCH_DEFAULT_ALGORITHM,
                                    MultiPatternSearchAlgorithmIds.AHO_CORASICK
                            )
                    );
                }
        );
    }

    private String[] algorithmIds(RuntimeSettings settings) {
        return settings.optional(
                        RuntimeSettingKeys.MULTI_PATTERN_SEARCH_ALGORITHMS,
                        MultiPatternSearchAlgorithmIds.DEFAULT_ALGORITHMS
                )
                .split(",");
    }
}
