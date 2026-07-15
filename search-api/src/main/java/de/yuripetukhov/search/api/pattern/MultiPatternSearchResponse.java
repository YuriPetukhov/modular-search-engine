package de.yuripetukhov.search.api.pattern;

import java.util.List;
import java.util.Objects;

public record MultiPatternSearchResponse(
        List<String> patterns,
        String algorithmId,
        boolean caseSensitive,
        int limit,
        int scannedDocumentCount,
        int matchedDocumentCount,
        int totalMatchCount,
        long elapsedNanos,
        List<MultiPatternSearchHit> hits
) {

    public MultiPatternSearchResponse {
        Objects.requireNonNull(patterns, "Patterns must not be null");
        Objects.requireNonNull(algorithmId, "Algorithm ID must not be null");
        Objects.requireNonNull(hits, "Pattern search hits must not be null");

        patterns = sanitizePatterns(patterns);

        if (algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Algorithm ID must not be blank"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Multi-pattern search limit must be positive"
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

        algorithmId = algorithmId.trim();
        hits = List.copyOf(hits);
    }

    public int hitCount() {
        return hits.size();
    }

    public double elapsedMillis() {
        return elapsedNanos / 1_000_000.0;
    }

    private static List<String> sanitizePatterns(List<String> rawPatterns) {
        List<String> result = rawPatterns.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(pattern -> !pattern.isBlank())
                .distinct()
                .toList();

        if (result.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one pattern is required"
            );
        }

        return result;
    }
}
