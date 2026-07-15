package de.yuripetukhov.search.api.statistics;

import java.util.List;


public record CorpusStatisticsComparisonResponse(
        int topTermLimit,
        List<CorpusStatisticsResponse> results
) {

    public CorpusStatisticsComparisonResponse {
        if (topTermLimit <= 0) {
            throw new IllegalArgumentException(
                    "Top term limit must be positive"
            );
        }
        results = List.copyOf(results);
    }
}
