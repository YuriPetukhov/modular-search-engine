package de.yuripetukhov.search.spi.source;

import de.yuripetukhov.search.api.source.SourceSyncReport;

import java.util.Objects;

public final class SourceSyncException extends RuntimeException {

    private final SourceSyncReport report;

    public SourceSyncException(
            String message,
            SourceSyncReport report,
            Throwable cause
    ) {
        super(message, cause);
        this.report = Objects.requireNonNull(
                report,
                "Source sync report must not be null"
        );
    }

    public SourceSyncReport report() {
        return report;
    }
}
