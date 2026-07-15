package de.yuripetukhov.search.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class MapRuntimeSettings implements RuntimeSettings {

    private final Map<String, String> settings;

    public MapRuntimeSettings(Map<String, String> settings) {
        Objects.requireNonNull(settings, "Settings must not be null");

        Map<String, String> normalized = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : settings.entrySet()) {
            String key = requireText(entry.getKey(), "Setting key");
            String value = requireText(entry.getValue(), "Setting value");
            normalized.put(key, value);
        }

        this.settings = Map.copyOf(normalized);
    }

    @Override
    public String required(String key) {
        String normalizedKey = requireText(key, "Setting key");
        String value = settings.get(normalizedKey);

        if (value == null) {
            throw new IllegalStateException(
                    "Required runtime setting is missing: "
                            + normalizedKey
            );
        }

        return value;
    }

    @Override
    public String optional(
            String key,
            String defaultValue
    ) {
        String normalizedKey = requireText(key, "Setting key");
        String normalizedDefault = requireText(
                defaultValue,
                "Default setting value"
        );

        return settings.getOrDefault(
                normalizedKey,
                normalizedDefault
        );
    }

    @Override
    public boolean booleanValue(
            String key,
            boolean defaultValue
    ) {
        String normalizedKey = requireText(key, "Setting key");
        String value = settings.get(normalizedKey);

        if (value == null) {
            return defaultValue;
        }

        if ("true".equalsIgnoreCase(value)) {
            return true;
        }

        if ("false".equalsIgnoreCase(value)) {
            return false;
        }

        throw new IllegalStateException(
                "Runtime setting must be true or false: "
                        + normalizedKey
                        + "="
                        + value
        );
    }

    @Override
    public Map<String, String> snapshot() {
        return settings;
    }

    private String requireText(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return value.trim();
    }
}
