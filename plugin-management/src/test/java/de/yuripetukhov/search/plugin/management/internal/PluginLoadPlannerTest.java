package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginLoadPlannerTest {

    private final PluginLoadPlanner planner = new PluginLoadPlanner();

    @Test
    void shouldOrderPluginsByDependenciesAndThenById() {
        PluginDescriptor base = descriptor("base");
        PluginDescriptor alpha = descriptor("alpha");
        PluginDescriptor feature = descriptor("feature", "base");
        PluginDescriptor application = descriptor("application", "feature", "alpha");

        List<String> ids = planner.plan(List.of(application, feature, base, alpha))
                .stream()
                .map(PluginDescriptor::id)
                .toList();

        assertEquals(List.of("alpha", "base", "feature", "application"), ids);
    }

    @Test
    void shouldRejectDuplicatePluginIds() {
        PluginManagementException exception = assertThrows(
                PluginManagementException.class,
                () -> planner.plan(List.of(descriptor("same"), descriptor("same")))
        );

        assertTrue(exception.getMessage().contains("Duplicate plugin ID"));
    }

    @Test
    void shouldRejectMissingDependency() {
        PluginManagementException exception = assertThrows(
                PluginManagementException.class,
                () -> planner.plan(List.of(descriptor("feature", "missing")))
        );

        assertTrue(exception.getMessage().contains("requires missing plugin"));
    }

    @Test
    void shouldRejectCircularDependency() {
        PluginManagementException exception = assertThrows(
                PluginManagementException.class,
                () -> planner.plan(List.of(
                        descriptor("first", "second"),
                        descriptor("second", "first")
                ))
        );

        assertTrue(exception.getMessage().contains("Circular plugin dependency"));
    }

    private PluginDescriptor descriptor(String id, String... dependencies) {
        return new PluginDescriptor(
                id,
                "1.0",
                "example." + id,
                Path.of(id + ".jar"),
                List.of(dependencies)
        );
    }
}
