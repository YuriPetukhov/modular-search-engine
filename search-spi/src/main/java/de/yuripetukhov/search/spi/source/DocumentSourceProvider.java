package de.yuripetukhov.search.spi.source;

import de.yuripetukhov.search.api.source.SourceDescriptor;

public interface DocumentSourceProvider {

    String typeId();

    DocumentSource create(SourceDescriptor descriptor);
}
