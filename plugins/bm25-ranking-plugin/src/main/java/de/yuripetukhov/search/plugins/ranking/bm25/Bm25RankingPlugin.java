package de.yuripetukhov.search.plugins.ranking.bm25;

import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;

public final class Bm25RankingPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                RankingAlgorithm.class,
                "bm25",
                resolver -> {
                    RuntimeSettings settings =
                            resolver.resolve(
                                    RuntimeSettings.class,
                                    RuntimeComponents
                                            .RUNTIME_SETTINGS_ID
                            );

                    return new Bm25RankingAlgorithm(
                            doubleSetting(
                                    settings,
                                    RuntimeSettingKeys.RANKING_BM25_K1,
                                    Bm25RankingAlgorithm.DEFAULT_K1
                            ),
                            doubleSetting(
                                    settings,
                                    RuntimeSettingKeys.RANKING_BM25_B,
                                    Bm25RankingAlgorithm.DEFAULT_B
                            )
                    );
                }
        );
    }

    private double doubleSetting(
            RuntimeSettings settings,
            String key,
            double defaultValue
    ) {
        String value = settings.optional(
                key,
                Double.toString(defaultValue)
        );

        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    "Runtime setting must be a number: "
                            + key
                            + "="
                            + value,
                    exception
            );
        }
    }
}
