package de.yuripetukhov.search.api.similarity;

import java.util.List;
import java.util.Objects;

public record SimilaritySearchComparisonResponse(
        double minScore,
        int limit,
        List<SimilaritySearchResponse> results
) {

    public SimilaritySearchComparisonResponse {
        Objects.requireNonNull(results, "Similarity search results must not be null");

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

        results = List.copyOf(results);
    }
}
