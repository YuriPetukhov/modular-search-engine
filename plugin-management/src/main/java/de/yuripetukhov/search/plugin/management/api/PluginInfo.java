package de.yuripetukhov.search.plugin.management.api;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public record PluginInfo(String id, String version, String mainClass,
                         Path jarPath, List<String> requiredPluginIds,
                         List<ComponentInfo> components) {
    public PluginInfo {
        Objects.requireNonNull(id, "Plugin ID must not be null");
        Objects.requireNonNull(version, "Plugin version must not be null");
        Objects.requireNonNull(mainClass, "Plugin main class must not be null");
        Objects.requireNonNull(jarPath, "Plugin JAR path must not be null");
        requiredPluginIds = List.copyOf(requiredPluginIds);
        components = List.copyOf(components);
    }
}
