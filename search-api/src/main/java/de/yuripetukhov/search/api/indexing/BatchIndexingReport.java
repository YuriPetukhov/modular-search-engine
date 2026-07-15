package de.yuripetukhov.search.api.indexing;

public record BatchIndexingReport(
        int documentCount,
        int requestedParallelism,
        int workerCount,
        int segmentCount,
        long analysisNanos,
        long mergeNanos,
        long saveNanos,
        long totalNanos
) {

    public BatchIndexingReport {
        if (documentCount < 0) {
            throw new IllegalArgumentException(
                    "Document count must not be negative"
            );
        }

        if (requestedParallelism <= 0) {
            throw new IllegalArgumentException(
                    "Requested parallelism must be positive"
            );
        }

        if (workerCount < 0 || segmentCount < 0) {
            throw new IllegalArgumentException(
                    "Worker and segment counts must not be negative"
            );
        }

        if (analysisNanos < 0
                || mergeNanos < 0
                || saveNanos < 0
                || totalNanos < 0) {
            throw new IllegalArgumentException(
                    "Indexing times must not be negative"
            );
        }
    }

    public double analysisMillis() {
        return nanosToMillis(analysisNanos);
    }

    public double mergeMillis() {
        return nanosToMillis(mergeNanos);
    }

    public double saveMillis() {
        return nanosToMillis(saveNanos);
    }

    public double totalMillis() {
        return nanosToMillis(totalNanos);
    }

    private static double nanosToMillis(long nanos) {
        return nanos / 1_000_000.0;
    }
}
