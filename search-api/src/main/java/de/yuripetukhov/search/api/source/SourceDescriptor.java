package de.yuripetukhov.search.api.source;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public record SourceDescriptor(
        String sourceId,
        String typeId,
        Map<String, String> properties
) {

    private static final Pattern SOURCE_ID_PATTERN =
            Pattern.compile("[A-Za-z0-9._-]+");

    public SourceDescriptor {
        sourceId = requireText(sourceId, "Source ID");

        if (!SOURCE_ID_PATTERN.matcher(sourceId).matches()) {
            throw new IllegalArgumentException(
                    "Source ID may contain only letters, digits, "
                            + "dot, underscore and hyphen: "
                            + sourceId
            );
        }
        typeId = requireText(typeId, "Source type ID");
        Objects.requireNonNull(
                properties,
                "Source properties must not be null"
        );

        Map<String, String> normalized = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : properties.entrySet()) {
            String key = requireText(
                    entry.getKey(),
                    "Source property key"
            );
            String value = Objects.requireNonNull(
                    entry.getValue(),
                    "Source property value must not be null: " + key
            ).trim();
            normalized.put(key, value);
        }

        properties = Collections.unmodifiableMap(normalized);
    }

    public String requiredProperty(String key) {
        String normalizedKey = requireText(
                key,
                "Source property key"
        );
        String value = properties.get(normalizedKey);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required source property is missing: "
                            + sourceId
                            + "."
                            + normalizedKey
            );
        }

        return value;
    }

    public String optionalProperty(
            String key,
            String defaultValue
    ) {
        String normalizedKey = requireText(
                key,
                "Source property key"
        );
        String normalizedDefault = Objects.requireNonNull(
                defaultValue,
                "Default source property value must not be null"
        );

        return properties.getOrDefault(
                normalizedKey,
                normalizedDefault
        );
    }

    private static String requireText(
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
