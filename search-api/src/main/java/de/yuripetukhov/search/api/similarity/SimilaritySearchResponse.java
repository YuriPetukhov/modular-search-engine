package de.yuripetukhov.search.api.similarity;

import java.util.List;
import java.util.Objects;

public record SimilaritySearchResponse(
        String algorithmId,
        double minScore,
        int limit,
        int scannedDocumentCount,
        int comparedPairCount,
        int matchedPairCount,
        long elapsedNanos,
        List<SimilarDocumentHit> hits
) {

    public SimilaritySearchResponse {
        Objects.requireNonNull(algorithmId, "Algorithm ID must not be null");
        Objects.requireNonNull(hits, "Similarity search hits must not be null");

        if (algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Algorithm ID must not be blank"
            );
        }

        if (Double.isNaN(minScore) || Double.isInfinite(minScore)) {
            throw new IllegalArgumentException(
                    "Minimum similarity score must be a finite number"
            );
        }

        if (minScore < 0.0 || minScore > 1.0) {
            throw new IllegalArgumentException(
                    "Minimum similarity score must be from 0.0 to 1.0"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Similarity search limit must be positive"
            );
        }

        if (scannedDocumentCount < 0) {
            throw new IllegalArgumentException(
                    "Scanned document count must not be negative"
            );
        }

        if (comparedPairCount < 0) {
            throw new IllegalArgumentException(
                    "Compared pair count must not be negative"
            );
        }

        if (matchedPairCount < 0) {
            throw new IllegalArgumentException(
                    "Matched pair count must not be negative"
            );
        }

        if (matchedPairCount > comparedPairCount) {
            throw new IllegalArgumentException(
                    "Matched pair count must not exceed compared pair count"
            );
        }

        if (elapsedNanos < 0L) {
            throw new IllegalArgumentException(
                    "Elapsed nanos must not be negative"
            );
        }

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
