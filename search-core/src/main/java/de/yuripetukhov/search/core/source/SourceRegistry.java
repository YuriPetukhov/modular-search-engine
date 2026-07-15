package de.yuripetukhov.search.core.source;

import de.yuripetukhov.search.api.source.SourceDescriptor;

import java.util.List;
import java.util.Optional;

public interface SourceRegistry {

    List<SourceDescriptor> findAll();

    Optional<SourceDescriptor> find(String sourceId);
}
