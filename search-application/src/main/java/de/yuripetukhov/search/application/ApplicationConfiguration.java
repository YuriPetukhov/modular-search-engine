package de.yuripetukhov.search.application;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

public record ApplicationConfiguration(
        Path pluginsDirectory,
        Map<String, String> componentBindings,
        Map<String, String> runtimeSettings
) {

    public ApplicationConfiguration {
        Objects.requireNonNull(
                pluginsDirectory,
                "Plugin directory must not be null"
        );
        Objects.requireNonNull(
                componentBindings,
                "Component bindings must not be null"
        );
        Objects.requireNonNull(
                runtimeSettings,
                "Runtime settings must not be null"
        );

        pluginsDirectory = pluginsDirectory
                .toAbsolutePath()
                .normalize();
        componentBindings = Map.copyOf(componentBindings);
        runtimeSettings = Map.copyOf(runtimeSettings);
    }
}
