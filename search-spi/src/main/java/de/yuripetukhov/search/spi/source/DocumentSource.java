package de.yuripetukhov.search.spi.source;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceScanRequest;

public interface DocumentSource extends AutoCloseable {

    SourceDescriptor descriptor();

    SourceScan openScan(SourceScanRequest request);

    @Override
    default void close() {
    }
}
