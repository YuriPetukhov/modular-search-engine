package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static java.nio.file.Files.newOutputStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginDescriptorReaderTest {

    @TempDir
    Path directory;

    @Test
    void shouldReadAndNormalizeDescriptor() throws IOException {
        Path jar = createJar(
                "plugin.jar",
                "plugin.id = sample\n"
                        + "plugin.version = 1.2.3\n"
                        + "plugin.class = example.SamplePlugin\n"
                        + "plugin.requires = core, api, core,  \n"
        );

        PluginDescriptor descriptor = new PluginDescriptorReader().read(jar);

        assertEquals("sample", descriptor.id());
        assertEquals("1.2.3", descriptor.version());
        assertEquals("example.SamplePlugin", descriptor.mainClass());
        assertEquals(List.of("core", "api"), descriptor.requiredPluginIds());
        assertEquals(jar.toAbsolutePath().normalize(), descriptor.jarPath());
    }

    @Test
    void shouldRejectJarWithoutDescriptor() throws IOException {
        Path jar = createJar("empty.jar", null);

        PluginManagementException exception = assertThrows(
                PluginManagementException.class,
                () -> new PluginDescriptorReader().read(jar)
        );

        assertTrue(exception.getMessage().contains("descriptor is missing"));
    }

    @Test
    void shouldRejectMissingRequiredProperty() throws IOException {
        Path jar = createJar(
                "invalid.jar",
                "plugin.id = sample\nplugin.version = 1.0\n"
        );

        PluginManagementException exception = assertThrows(
                PluginManagementException.class,
                () -> new PluginDescriptorReader().read(jar)
        );

        assertTrue(exception.getMessage().contains("plugin.class"));
    }

    private Path createJar(String name, String descriptor) throws IOException {
        Path jar = directory.resolve(name);
        try (JarOutputStream output = new JarOutputStream(newOutputStream(jar))) {
            if (descriptor != null) {
                JarEntry entry = new JarEntry("META-INF/modular-search/plugin.properties");
                output.putNextEntry(entry);
                output.write(descriptor.getBytes(StandardCharsets.ISO_8859_1));
                output.closeEntry();
            }
        }
        return jar;
    }
}
