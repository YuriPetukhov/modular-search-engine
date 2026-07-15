package de.yuripetukhov.search.api.source;

import java.util.List;
import java.util.Objects;

public record SourceSyncReport(
        String sourceId,
        long scannedCount,
        long indexedCount,
        long skippedCount,
        long failedCount,
        int batchCount,
        long analysisNanos,
        long mergeNanos,
        long saveNanos,
        long totalNanos,
        List<SourceScanError> errors
) {

    public SourceSyncReport {
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException(
                    "Source ID must not be blank"
            );
        }
        sourceId = sourceId.trim();
        requireNonNegative(scannedCount, "Scanned count");
        requireNonNegative(indexedCount, "Indexed count");
        requireNonNegative(skippedCount, "Skipped count");
        requireNonNegative(failedCount, "Failed count");
        requireNonNegative(batchCount, "Batch count");
        requireNonNegative(analysisNanos, "Analysis time");
        requireNonNegative(mergeNanos, "Merge time");
        requireNonNegative(saveNanos, "Save time");
        requireNonNegative(totalNanos, "Total time");
        Objects.requireNonNull(errors, "Errors must not be null");
        errors = List.copyOf(errors);
    }

    public double analysisMillis() {
        return analysisNanos / 1_000_000.0;
    }

    public double mergeMillis() {
        return mergeNanos / 1_000_000.0;
    }

    public double saveMillis() {
        return saveNanos / 1_000_000.0;
    }

    public double totalMillis() {
        return totalNanos / 1_000_000.0;
    }

    public boolean successful() {
        return failedCount == 0;
    }

    private static void requireNonNegative(
            long value,
            String fieldName
    ) {
        if (value < 0) {
            throw new IllegalArgumentException(
                    fieldName + " must not be negative"
            );
        }
    }
}
