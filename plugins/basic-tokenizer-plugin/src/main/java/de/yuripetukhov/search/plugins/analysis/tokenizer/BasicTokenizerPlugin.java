package de.yuripetukhov.search.plugins.analysis.tokenizer;

import de.yuripetukhov.search.spi.analysis.TokenizerAlgorithm;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;

public final class BasicTokenizerPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                TokenizerAlgorithm.class,
                "basic-tokenizer",
                resolver -> new BasicTokenizerAlgorithm()
        );
    }
}
