package de.yuripetukhov.search.plugin.management.internal;

import de.yuripetukhov.search.plugin.management.api.PluginManagementException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class JarPluginDiscovery {
    List<Path> discover(Path directory) {
        if (!Files.isDirectory(directory)) {
            throw new PluginManagementException("Plugin directory does not exist: " + directory);
        }
        try (var paths = Files.list(directory)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".jar"))
                    .sorted().toList();
        } catch (IOException e) {
            throw new PluginManagementException("Failed to scan plugin directory: " + directory, e);
        }
    }
}
