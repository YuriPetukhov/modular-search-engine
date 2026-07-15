package de.yuripetukhov.search.spi.vector;

import de.yuripetukhov.search.api.vector.VectorSearchComparisonResponse;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;

import java.util.List;




public interface VectorSearchService {

    List<String> algorithmIds();

    String defaultAlgorithmId();

    VectorSearchResponse search(
            String query,
            String algorithmId,
            int limit
    );

    VectorSearchComparisonResponse compare(
            String query,
            int limit
    );
}
