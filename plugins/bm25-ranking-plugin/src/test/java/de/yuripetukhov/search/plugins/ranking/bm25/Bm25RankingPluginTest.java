package de.yuripetukhov.search.plugins.ranking.bm25;

import de.yuripetukhov.search.runtime.MapRuntimeSettings;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.spi.plugin.PluginComponentResolver;
import de.yuripetukhov.search.spi.plugin.PluginComponentFactory;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Bm25RankingPluginTest {

    @Test
    void readsBm25SettingsFromRuntimeConfiguration() {
        CapturingRegistrar registrar = new CapturingRegistrar();
        new Bm25RankingPlugin().register(registrar);

        RankingAlgorithm algorithm = registrar.factory.create(resolver(Map.of(
                RuntimeSettingKeys.RANKING_BM25_K1, "1.5",
                RuntimeSettingKeys.RANKING_BM25_B, "0.5"
        )));

        assertEquals(1.5, ((Bm25RankingAlgorithm) algorithm).k1(), 0.001);
        assertEquals(0.5, ((Bm25RankingAlgorithm) algorithm).b(), 0.001);
    }

    @Test
    void rejectsInvalidNumericSettings() {
        CapturingRegistrar registrar = new CapturingRegistrar();
        new Bm25RankingPlugin().register(registrar);

        assertThrows(
                IllegalStateException.class,
                () -> registrar.factory.create(resolver(Map.of(
                        RuntimeSettingKeys.RANKING_BM25_K1, "invalid"
                )))
        );
    }

    private static PluginComponentResolver resolver(
            Map<String, String> settings
    ) {
        Map<String, Object> components = new HashMap<>();
        components.put(
                RuntimeComponents.RUNTIME_SETTINGS_ID,
                new MapRuntimeSettings(settings)
        );

        return new PluginComponentResolver() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> T resolve(Class<T> contract, String componentId) {
                Object component = components.get(componentId);

                if (component == null) {
                    throw new IllegalStateException(
                            "Missing component: " + componentId
                    );
                }

                return (T) component;
            }
        };
    }

    private static final class CapturingRegistrar implements PluginRegistrar {

        private PluginComponentFactory<RankingAlgorithm> factory;

        @Override
        public <T> void register(
                Class<T> contract,
                String componentId,
                PluginComponentFactory<? extends T> factory
        ) {
            this.factory = (PluginComponentFactory<RankingAlgorithm>) factory;
        }
    }
}
