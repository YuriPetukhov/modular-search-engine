package de.yuripetukhov.search.plugin.management.internal;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

record PluginDescriptor(String id, String version, String mainClass,
                        Path jarPath, List<String> requiredPluginIds) {
    PluginDescriptor {
        Objects.requireNonNull(id);
        Objects.requireNonNull(version);
        Objects.requireNonNull(mainClass);
        Objects.requireNonNull(jarPath);
        requiredPluginIds = List.copyOf(requiredPluginIds);
    }
}
