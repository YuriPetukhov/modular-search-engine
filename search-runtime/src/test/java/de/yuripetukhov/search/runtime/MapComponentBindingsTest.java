package de.yuripetukhov.search.runtime;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MapComponentBindingsTest {

    @Test
    void returnsConfiguredComponentId() {
        ComponentBindings bindings = new MapComponentBindings(
                Map.of("index.algorithm.id", "sorted-inverted-index")
        );

        assertEquals(
                "sorted-inverted-index",
                bindings.requiredId("index.algorithm.id")
        );
    }

    @Test
    void failsForMissingBinding() {
        ComponentBindings bindings = new MapComponentBindings(Map.of());

        assertThrows(
                IllegalStateException.class,
                () -> bindings.requiredId("index.algorithm.id")
        );
    }
}
