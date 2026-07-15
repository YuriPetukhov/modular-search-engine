package de.yuripetukhov.search.api.search;

import java.util.List;
import java.util.Objects;

public record SearchResponse(
        String query,
        SearchMode mode,
        List<String> terms,
        List<SearchHit> hits
) {

    public SearchResponse {
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(mode, "Search mode must not be null");
        Objects.requireNonNull(terms, "Search terms must not be null");
        Objects.requireNonNull(hits, "Search hits must not be null");

        terms = List.copyOf(terms);
        hits = List.copyOf(hits);
    }

    public int hitCount() {
        return hits.size();
    }
}
