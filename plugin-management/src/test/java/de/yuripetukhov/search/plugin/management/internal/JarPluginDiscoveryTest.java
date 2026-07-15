package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JarPluginDiscoveryTest {

    @TempDir
    Path directory;

    @Test
    void shouldReturnOnlySortedJarFiles() throws IOException {
        Path second = Files.createFile(directory.resolve("b.jar"));
        Files.createFile(directory.resolve("notes.txt"));
        Path first = Files.createFile(directory.resolve("a.jar"));
        Files.createDirectory(directory.resolve("nested.jar"));

        assertEquals(
                List.of(first, second),
                new JarPluginDiscovery().discover(directory)
        );
    }

    @Test
    void shouldRejectMissingDirectory() {
        assertThrows(
                PluginManagementException.class,
                () -> new JarPluginDiscovery().discover(directory.resolve("missing"))
        );
    }
}
