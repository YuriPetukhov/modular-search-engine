package de.yuripetukhov.search.api.statistics;

import java.util.List;


public record CorpusStatisticsResponse(
        String algorithmId,
        int documentCount,
        long totalTokenCount,
        long uniqueTermEstimate,
        int topTermLimit,
        long elapsedNanos,
        long memoryBytesApprox,
        String summary,
        List<CorpusTermStat> topTerms
) {

    public CorpusStatisticsResponse {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Statistics algorithm ID must not be blank"
            );
        }
        if (documentCount < 0) {
            throw new IllegalArgumentException(
                    "Document count must not be negative"
            );
        }
        if (totalTokenCount < 0) {
            throw new IllegalArgumentException(
                    "Total token count must not be negative"
            );
        }
        if (uniqueTermEstimate < 0) {
            throw new IllegalArgumentException(
                    "Unique term estimate must not be negative"
            );
        }
        if (topTermLimit <= 0) {
            throw new IllegalArgumentException(
                    "Top term limit must be positive"
            );
        }
        if (elapsedNanos < 0) {
            throw new IllegalArgumentException(
                    "Elapsed time must not be negative"
            );
        }
        if (memoryBytesApprox < 0) {
            throw new IllegalArgumentException(
                    "Approximate memory usage must not be negative"
            );
        }
        algorithmId = algorithmId.trim();
        summary = summary == null ? "" : summary.trim();
        topTerms = List.copyOf(topTerms);
    }

    public double elapsedMillis() {
        return elapsedNanos / 1_000_000.0;
    }

    public int topTermCount() {
        return topTerms.size();
    }
}
