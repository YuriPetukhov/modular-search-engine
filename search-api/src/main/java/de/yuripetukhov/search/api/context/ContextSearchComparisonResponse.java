package de.yuripetukhov.search.api.context;

import java.util.List;
import java.util.Objects;

public record ContextSearchComparisonResponse(
        String query,
        boolean caseSensitive,
        int contextWords,
        int limit,
        List<ContextSearchResponse> results
) {

    public ContextSearchComparisonResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(results, "Context search results must not be null");

        if (query.isBlank()) {
            throw new IllegalArgumentException("Query must not be blank");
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

        query = query.trim();
        results = List.copyOf(results);
    }
}
