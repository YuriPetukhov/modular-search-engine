package de.yuripetukhov.search.api.exact;

import java.util.List;
import java.util.Objects;

public record ExactSearchComparisonResponse(
        String query,
        boolean caseSensitive,
        int limit,
        List<ExactSearchResponse> results
) {

    public ExactSearchComparisonResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(results, "Comparison results must not be null");

        if (query.isBlank()) {
            throw new IllegalArgumentException("Query must not be blank");
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Exact search limit must be positive"
            );
        }

        query = query.trim();
        results = List.copyOf(results);
    }
}
