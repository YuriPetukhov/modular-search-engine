package de.yuripetukhov.search.api.pattern;

import java.util.List;
import java.util.Objects;

public record MultiPatternSearchComparisonResponse(
        List<String> patterns,
        boolean caseSensitive,
        int limit,
        List<MultiPatternSearchResponse> results
) {

    public MultiPatternSearchComparisonResponse {
        Objects.requireNonNull(patterns, "Patterns must not be null");
        Objects.requireNonNull(results, "Comparison results must not be null");

        patterns = patterns.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(pattern -> !pattern.isBlank())
                .distinct()
                .toList();

        if (patterns.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one pattern is required"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Multi-pattern search limit must be positive"
            );
        }

        results = List.copyOf(results);
    }
}
