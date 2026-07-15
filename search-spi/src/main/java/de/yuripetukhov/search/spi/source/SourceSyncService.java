package de.yuripetukhov.search.spi.source;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceSyncReport;

import java.util.List;
import java.util.Optional;

public interface SourceSyncService {

    List<SourceDescriptor> sources();

    SourceSyncReport sync(
            String sourceId,
            int parallelism
    );

    SourceSyncReport sync(
            SourceDescriptor descriptor,
            int parallelism
    );

    Optional<SourceSyncReport> lastReport(String sourceId);
}
