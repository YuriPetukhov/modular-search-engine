package de.yuripetukhov.search.application;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.runtime.RuntimeSettingKeys;
import de.yuripetukhov.search.runtime.RuntimeSettings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class SourceDescriptorReader {

    private static final int DEFAULT_BATCH_SIZE = 1_000;

    List<SourceDescriptor> read(RuntimeSettings settings) {
        Objects.requireNonNull(
                settings,
                "Runtime settings must not be null"
        );

        Map<String, String> snapshot = settings.snapshot();
        String configuredSources = snapshot.getOrDefault(
                RuntimeSettingKeys.DOCUMENT_SOURCES,
                ""
        );

        if (configuredSources.isBlank()) {
            return List.of();
        }

        Set<String> sourceIds = new LinkedHashSet<>();

        for (String token : configuredSources.split(",")) {
            String sourceId = token.trim();

            if (sourceId.isEmpty()) {
                continue;
            }
            if (!sourceIds.add(sourceId)) {
                throw new IllegalStateException(
                        "Duplicate configured document source: "
                                + sourceId
                );
            }
        }

        List<SourceDescriptor> descriptors = new ArrayList<>();

        for (String sourceId : sourceIds) {
            String prefix = "document.source."
                    + sourceId
                    + ".";
            String typeKey = prefix + "type";
            String typeId = snapshot.get(typeKey);

            if (typeId == null || typeId.isBlank()) {
                throw new IllegalStateException(
                        "Required source type is missing: "
                                + typeKey
                );
            }

            Map<String, String> properties = new LinkedHashMap<>();

            snapshot.entrySet()
                    .stream()
                    .filter(entry -> entry.getKey().startsWith(prefix))
                    .filter(entry -> !entry.getKey().equals(typeKey))
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> properties.put(
                            entry.getKey().substring(prefix.length()),
                            entry.getValue()
                    ));

            descriptors.add(new SourceDescriptor(
                    sourceId,
                    typeId,
                    properties
            ));
        }

        return List.copyOf(descriptors);
    }

    int batchSize(RuntimeSettings settings) {
        String value = settings.optional(
                RuntimeSettingKeys.SOURCE_SYNC_BATCH_SIZE,
                Integer.toString(DEFAULT_BATCH_SIZE)
        );

        try {
            int parsed = Integer.parseInt(value);

            if (parsed <= 0) {
                throw new IllegalStateException(
                        "Runtime setting must be positive: "
                                + RuntimeSettingKeys
                                .SOURCE_SYNC_BATCH_SIZE
                                + "="
                                + value
                );
            }

            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    "Runtime setting must be an integer: "
                            + RuntimeSettingKeys
                            .SOURCE_SYNC_BATCH_SIZE
                            + "="
                            + value,
                    exception
            );
        }
    }
}
