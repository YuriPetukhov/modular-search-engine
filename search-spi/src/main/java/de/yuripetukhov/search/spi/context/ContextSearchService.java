package de.yuripetukhov.search.spi.context;

import de.yuripetukhov.search.api.context.ContextSearchComparisonResponse;
import de.yuripetukhov.search.api.context.ContextSearchResponse;

import java.util.List;

public interface ContextSearchService {

    List<String> algorithmIds();

    String defaultAlgorithmId();

    ContextSearchResponse search(
            String query,
            String algorithmId,
            boolean caseSensitive,
            int contextWords,
            int limit
    );

    ContextSearchComparisonResponse compare(
            String query,
            boolean caseSensitive,
            int contextWords,
            int limit
    );
}
