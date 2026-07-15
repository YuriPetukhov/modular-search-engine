package de.yuripetukhov.search.api.source;

import java.net.URI;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record SourceDocument(
        String sourceId,
        String externalId,
        URI uri,
        String title,
        String content,
        String mediaType,
        Instant modifiedAt,
        String version,
        Map<String, String> metadata
) {

    public SourceDocument {
        sourceId = requireText(sourceId, "Source ID");
        externalId = requireText(externalId, "External document ID");
        title = normalizeOptional(title);
        content = requireText(content, "Document content");
        mediaType = normalizeWithDefault(
                mediaType,
                "text/plain"
        );
        version = normalizeOptional(version);
        Objects.requireNonNull(
                metadata,
                "Document metadata must not be null"
        );

        Map<String, String> normalized = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : metadata.entrySet()) {
            String key = requireText(
                    entry.getKey(),
                    "Metadata key"
            );
            String value = Objects.requireNonNull(
                    entry.getValue(),
                    "Metadata value must not be null: " + key
            );
            normalized.put(key, value);
        }

        metadata = Collections.unmodifiableMap(normalized);
    }

    private static String normalizeOptional(String value) {
        return value == null ? "" : value.trim();
    }

    private static String normalizeWithDefault(
            String value,
            String defaultValue
    ) {
        String normalized = normalizeOptional(value);
        return normalized.isEmpty() ? defaultValue : normalized;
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
