package de.yuripetukhov.search.api.context;

import java.util.List;
import java.util.Objects;

public record ContextSearchResponse(
        String query,
        String algorithmId,
        boolean caseSensitive,
        int contextWords,
        int limit,
        int scannedDocumentCount,
        int matchedDocumentCount,
        int totalMatchCount,
        long elapsedNanos,
        List<ContextSearchHit> hits
) {

    public ContextSearchResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(algorithmId, "Algorithm ID must not be null");
        Objects.requireNonNull(hits, "Context search hits must not be null");

        if (query.isBlank()) {
            throw new IllegalArgumentException("Query must not be blank");
        }

        if (algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Algorithm ID must not be blank"
            );
        }

        if (contextWords <= 0) {
            throw new IllegalArgumentException(
                    "Context word count must be positive"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Context search limit must be positive"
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

        if (totalMatchCount < 0) {
            throw new IllegalArgumentException(
                    "Total match count must not be negative"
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
