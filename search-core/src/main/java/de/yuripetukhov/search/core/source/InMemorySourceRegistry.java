package de.yuripetukhov.search.core.source;

import de.yuripetukhov.search.api.source.SourceDescriptor;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class InMemorySourceRegistry implements SourceRegistry {

    private final Map<String, SourceDescriptor> descriptors;

    public InMemorySourceRegistry(
            List<SourceDescriptor> descriptors
    ) {
        Objects.requireNonNull(
                descriptors,
                "Source descriptors must not be null"
        );

        Map<String, SourceDescriptor> byId = new LinkedHashMap<>();

        for (SourceDescriptor descriptor : descriptors) {
            Objects.requireNonNull(
                    descriptor,
                    "Source descriptor must not be null"
            );

            SourceDescriptor previous = byId.putIfAbsent(
                    descriptor.sourceId(),
                    descriptor
            );

            if (previous != null) {
                throw new IllegalArgumentException(
                        "Duplicate source ID: "
                                + descriptor.sourceId()
                );
            }
        }

        this.descriptors = Collections.unmodifiableMap(byId);
    }

    @Override
    public List<SourceDescriptor> findAll() {
        return List.copyOf(descriptors.values());
    }

    @Override
    public Optional<SourceDescriptor> find(String sourceId) {
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException(
                    "Source ID must not be blank"
            );
        }

        return Optional.ofNullable(
                descriptors.get(sourceId.trim())
        );
    }
}
