package de.yuripetukhov.search.runtime;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapRuntimeSettingsTest {

    @Test
    void resolvesRequiredOptionalAndBooleanValues() {
        RuntimeSettings settings = new MapRuntimeSettings(
                Map.of(
                        "path", "data/index.bin",
                        "enabled", "true"
                )
        );

        assertEquals(
                "data/index.bin",
                settings.required("path")
        );
        assertEquals(
                "fallback",
                settings.optional("missing", "fallback")
        );
        assertTrue(settings.booleanValue("enabled", false));
        assertFalse(settings.booleanValue("missing", false));
    }

    @Test
    void rejectsInvalidBooleanValue() {
        RuntimeSettings settings = new MapRuntimeSettings(
                Map.of("enabled", "yes")
        );

        assertThrows(
                IllegalStateException.class,
                () -> settings.booleanValue("enabled", false)
        );
    }
}
