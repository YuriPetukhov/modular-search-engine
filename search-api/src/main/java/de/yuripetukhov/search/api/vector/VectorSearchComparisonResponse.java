package de.yuripetukhov.search.api.vector;

import java.util.List;
import java.util.Objects;


public record VectorSearchComparisonResponse(
        String query,
        int limit,
        List<VectorSearchResponse> results
) {

    public VectorSearchComparisonResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(results, "Vector comparison results must not be null");

        query = query.trim();
        if (query.isBlank()) {
            throw new IllegalArgumentException("Vector search query is blank");
        }
        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Vector search limit must be positive"
            );
        }
        results = List.copyOf(results);
    }
}
