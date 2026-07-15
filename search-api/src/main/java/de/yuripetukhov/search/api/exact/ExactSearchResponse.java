package de.yuripetukhov.search.api.exact;

import java.util.List;
import java.util.Objects;

public record ExactSearchResponse(
        String query,
        String algorithmId,
        boolean caseSensitive,
        int limit,
        int scannedDocumentCount,
        int matchedDocumentCount,
        long elapsedNanos,
        List<ExactSearchHit> hits
) {

    public ExactSearchResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(algorithmId, "Algorithm ID must not be null");
        Objects.requireNonNull(hits, "Exact search hits must not be null");

        if (query.isBlank()) {
            throw new IllegalArgumentException("Query must not be blank");
        }

        if (algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Algorithm ID must not be blank"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Exact search limit must be positive"
            );
        }

        if (scannedDocumentCount < 0) {
            throw new IllegalArgumentException(
                    "Scanned document count must not be negative"
            );
        }

        if (matchedDocumentCount < 0) {
            throw new IllegalArgumentException(
                    "Matched document count must not be negative"
            );
        }

        if (matchedDocumentCount > scannedDocumentCount) {
            throw new IllegalArgumentException(
                    "Matched document count must not exceed scanned count"
            );
        }

        if (elapsedNanos < 0L) {
            throw new IllegalArgumentException(
                    "Elapsed nanos must not be negative"
            );
        }

        query = query.trim();
        algorithmId = algorithmId.trim();
        hits = List.copyOf(hits);
    }

    public int hitCount() {
        return hits.size();
    }

    public double elapsedMillis() {
        return elapsedNanos / 1_000_000.0;
    }
}
