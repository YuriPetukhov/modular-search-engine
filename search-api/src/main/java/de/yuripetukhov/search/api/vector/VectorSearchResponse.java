package de.yuripetukhov.search.api.vector;

import java.util.List;
import java.util.Objects;

public record VectorSearchResponse(
        String query,
        String algorithmId,
        int limit,
        int scannedDocumentCount,
        long elapsedNanos,
        String summary,
        List<VectorSearchHit> hits
) {

    public VectorSearchResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(algorithmId, "Algorithm ID must not be null");
        Objects.requireNonNull(hits, "Vector search hits must not be null");

        query = query.trim();
        algorithmId = algorithmId.trim();
        summary = summary == null ? "" : summary.trim();

        if (query.isBlank()) {
            throw new IllegalArgumentException("Vector search query is blank");
        }
        if (algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Vector search algorithm ID must not be blank"
            );
        }
        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Vector search limit must be positive"
            );
        }
        if (scannedDocumentCount < 0) {
            throw new IllegalArgumentException(
                    "Scanned document count must not be negative"
            );
        }
        if (elapsedNanos < 0L) {
            throw new IllegalArgumentException(
                    "Elapsed nanos must not be negative"
            );
        }

        hits = List.copyOf(hits);
    }

    public int hitCount() {
        return hits.size();
    }

    public double elapsedMillis() {
        return elapsedNanos / 1_000_000.0;
    }
}
