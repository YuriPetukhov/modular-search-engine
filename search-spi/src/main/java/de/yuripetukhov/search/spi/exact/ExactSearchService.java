package de.yuripetukhov.search.spi.exact;

import de.yuripetukhov.search.api.exact.ExactSearchComparisonResponse;
import de.yuripetukhov.search.api.exact.ExactSearchResponse;

import java.util.List;

public interface ExactSearchService {

    List<String> algorithmIds();

    String defaultAlgorithmId();

    ExactSearchResponse search(
            String query,
            String algorithmId,
            boolean caseSensitive,
            int limit
    );

    ExactSearchComparisonResponse compare(
            String query,
            boolean caseSensitive,
            int limit
    );
}
