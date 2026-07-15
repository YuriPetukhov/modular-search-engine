package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.runtime.MapRuntimeSettings;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebConfigurationTest {

    @Test
    void readsWebSettings() {
        WebConfiguration configuration = WebConfiguration.from(
                new MapRuntimeSettings(Map.of(
                        "web.host", "127.0.0.1",
                        "web.port", "9090",
                        "web.open-browser", "false",
                        "web.project-root", ".",
                        "web.upload.max-bytes", "1024",
                        "web.development-tasks.enabled", "true"
                ))
        );

        assertEquals(9090, configuration.port());
        assertEquals(1024, configuration.uploadMaxBytes());
        assertTrue(configuration.developmentTasksEnabled());
    }

    @Test
    void rejectsDevelopmentTasksOnPublicHost() {
        assertThrows(
                IllegalStateException.class,
                () -> WebConfiguration.from(
                        new MapRuntimeSettings(Map.of(
                                "web.host", "0.0.0.0",
                                "web.development-tasks.enabled", "true"
                        ))
                )
        );
    }
    @Test
    void acceptsZeroPortForIntegrationTests() {
        WebConfiguration configuration = WebConfiguration.from(
                new MapRuntimeSettings(Map.of(
                        "web.host", "127.0.0.1",
                        "web.port", "0",
                        "web.open-browser", "false"
                ))
        );

        assertEquals(0, configuration.port());
        assertEquals(
                "http://127.0.0.1:43210",
                configuration.baseUrl(43210)
        );
    }

}
