package de.yuripetukhov.search.spi.pattern;

import de.yuripetukhov.search.api.pattern.MultiPatternSearchComparisonResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchResponse;

import java.util.List;

public interface MultiPatternSearchService {

    List<String> algorithmIds();

    String defaultAlgorithmId();

    MultiPatternSearchResponse search(
            List<String> patterns,
            String algorithmId,
            boolean caseSensitive,
            int limit
    );

    MultiPatternSearchComparisonResponse compare(
            List<String> patterns,
            boolean caseSensitive,
            int limit
    );
}
