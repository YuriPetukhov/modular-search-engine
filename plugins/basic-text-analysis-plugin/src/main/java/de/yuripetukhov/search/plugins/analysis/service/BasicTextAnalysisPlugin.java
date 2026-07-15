package de.yuripetukhov.search.plugins.analysis.service;

import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.analysis.TokenizerAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;

public final class BasicTextAnalysisPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                TextAnalysisService.class,
                "basic-text-analysis",
                resolver -> {
                    ComponentBindings bindings = resolver.resolve(
                            ComponentBindings.class,
                            RuntimeComponents.COMPONENT_BINDINGS_ID
                    );

                    return new BasicTextAnalysisService(
                            resolver.resolve(
                                    TokenizerAlgorithm.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .TOKENIZER_ALGORITHM
                                    )
                            )
                    );
                }
        );
    }
}
