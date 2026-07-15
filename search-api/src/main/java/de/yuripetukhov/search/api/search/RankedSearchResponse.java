package de.yuripetukhov.search.api.search;

import java.util.List;
import java.util.Objects;

public record RankedSearchResponse(
        String query,
        List<String> terms,
        int limit,
        List<RankedSearchHit> hits
) {

    public RankedSearchResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(terms, "Search terms must not be null");
        Objects.requireNonNull(hits, "Ranked hits must not be null");

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Ranked search limit must be positive"
            );
        }

        terms = List.copyOf(terms);
        hits = List.copyOf(hits);
    }

    public int hitCount() {
        return hits.size();
    }
}
