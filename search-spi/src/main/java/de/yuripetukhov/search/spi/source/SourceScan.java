package de.yuripetukhov.search.spi.source;

import de.yuripetukhov.search.api.source.SourceScanItem;

public interface SourceScan extends AutoCloseable {

    boolean hasNext();

    SourceScanItem next();

    @Override
    default void close() {
    }
}
