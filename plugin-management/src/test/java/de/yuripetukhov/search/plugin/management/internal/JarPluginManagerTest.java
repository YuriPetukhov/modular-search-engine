package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.Container;
import de.yuripetukhov.search.container.api.ContainerBuilder;
import de.yuripetukhov.search.container.internal.MapContainerProvider;
import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static java.nio.file.Files.newOutputStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JarPluginManagerTest {

    @TempDir
    Path directory;

    @Test
    void shouldLoadPluginAndPublishCatalog() throws IOException {
        createPluginJar("sample.jar", "sample", SamplePlugin.class.getName());
        ContainerBuilder builder = new MapContainerProvider().createBuilder();

        try (JarPluginManager manager = new JarPluginManager()) {
            PluginCatalog catalog = manager.loadAll(directory, builder);

            assertEquals(1, catalog.plugins().size());
            assertEquals("sample", catalog.plugins().get(0).id());
            assertEquals(1, catalog.plugins().get(0).components().size());

            try (Container container = builder.build()) {
                GreetingService service = container.resolve(
                        ComponentKey.of(GreetingService.class, "greeting")
                );
                assertEquals("loaded", service.greet());
            }

            assertThrows(
                    PluginManagementException.class,
                    () -> manager.loadAll(directory, new MapContainerProvider().createBuilder())
            );
        }
    }

    @Test
    void shouldRejectLoadingAfterClose() {
        JarPluginManager manager = new JarPluginManager();
        manager.close();

        assertThrows(
                PluginManagementException.class,
                () -> manager.loadAll(directory, new MapContainerProvider().createBuilder())
        );
    }

    private void createPluginJar(String name, String id, String mainClass) throws IOException {
        Path jar = directory.resolve(name);
        String descriptor = "plugin.id=" + id + "\n"
                + "plugin.version=1.0\n"
                + "plugin.class=" + mainClass + "\n";

        try (JarOutputStream output = new JarOutputStream(newOutputStream(jar))) {
            output.putNextEntry(new JarEntry("META-INF/modular-search/plugin.properties"));
            output.write(descriptor.getBytes(StandardCharsets.ISO_8859_1));
            output.closeEntry();
        }
    }

    public static final class SamplePlugin implements Plugin {
        public SamplePlugin() {
        }

        @Override
        public void register(PluginRegistrar registrar) {
            registrar.register(GreetingService.class, "greeting", ignored -> () -> "loaded");
        }
    }

    public interface GreetingService {
        String greet();
    }
}
