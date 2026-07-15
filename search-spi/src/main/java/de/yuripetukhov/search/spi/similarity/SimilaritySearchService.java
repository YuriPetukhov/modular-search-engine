package de.yuripetukhov.search.spi.similarity;

import de.yuripetukhov.search.api.similarity.SimilaritySearchComparisonResponse;
import de.yuripetukhov.search.api.similarity.SimilaritySearchResponse;

import java.util.List;

public interface SimilaritySearchService {

    List<String> algorithmIds();

    String defaultAlgorithmId();

    SimilaritySearchResponse search(
            String algorithmId,
            double minScore,
            int limit
    );

    SimilaritySearchComparisonResponse compare(
            double minScore,
            int limit
    );
}
