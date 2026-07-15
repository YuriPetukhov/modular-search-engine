package de.yuripetukhov.search.application;

import de.yuripetukhov.search.runtime.RuntimeBindingKeys;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public final class ApplicationConfigurationReader {

    public ApplicationConfiguration read(Path configurationPath) {
        Properties properties = new Properties();

        try (InputStream stream =
                     Files.newInputStream(configurationPath)) {
            properties.load(stream);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to read configuration: "
                            + configurationPath,
                    exception
            );
        }

        Map<String, String> componentBindings =
                new LinkedHashMap<>();

        for (String bindingKey :
                RuntimeBindingKeys.requiredKeys()) {

            componentBindings.put(
                    bindingKey,
                    required(properties, bindingKey)
            );
        }

        Map<String, String> runtimeSettings =
                new LinkedHashMap<>();

        properties.stringPropertyNames()
                .stream()
                .sorted()
                .forEach(key -> runtimeSettings.put(
                        key,
                        required(properties, key)
                ));

        return new ApplicationConfiguration(
                Path.of(required(
                        properties,
                        "plugins.directory"
                )),
                componentBindings,
                runtimeSettings
        );
    }

    private String required(
            Properties properties,
            String key
    ) {
        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required property is missing: " + key
            );
        }

        return value.trim();
    }
}
