package de.yuripetukhov.search.spi.vector;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;

import java.util.List;




public interface DocumentVectorSearchAlgorithm {

    VectorSearchResponse search(
            String query,
            List<Document> documents,
            int limit
    );
}
