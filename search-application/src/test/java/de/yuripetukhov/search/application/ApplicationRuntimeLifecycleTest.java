package de.yuripetukhov.search.application;

import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugin.management.api.PluginManager;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApplicationRuntimeLifecycleTest {

    @Test
    void shouldCloseContainerBeforePluginManager() {
        List<String> closeOrder = new ArrayList<>();
        Container container = new RecordingContainer(closeOrder);
        PluginManager pluginManager = new RecordingPluginManager(
                closeOrder
        );

        ApplicationRuntime runtime = new ApplicationRuntime(
                container,
                List::of,
                pluginManager
        );

        runtime.close();
        runtime.close();

        assertEquals(
                List.of("container", "plugin-manager"),
                closeOrder
        );
    }

    private static final class RecordingContainer
            implements Container {

        private final List<String> closeOrder;

        private RecordingContainer(List<String> closeOrder) {
            this.closeOrder = closeOrder;
        }

        @Override
        public <T> T resolve(ComponentKey<T> key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void close() {
            closeOrder.add("container");
        }
    }

    private static final class RecordingPluginManager
            implements PluginManager {

        private final List<String> closeOrder;

        private RecordingPluginManager(List<String> closeOrder) {
            this.closeOrder = closeOrder;
        }

        @Override
        public PluginCatalog loadAll(
                Path pluginsDirectory,
                de.yuripetukhov.search.container.api.ComponentRegistrar
                        registrar
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void close() {
            closeOrder.add("plugin-manager");
        }
    }
}
