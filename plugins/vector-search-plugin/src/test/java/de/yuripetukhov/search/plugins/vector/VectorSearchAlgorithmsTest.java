package de.yuripetukhov.search.plugins.vector;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VectorSearchAlgorithmsTest {

    private static final List<Document> DOCUMENTS = List.of(
            new Document("d1", "java search engine"),
            new Document("d2", "database storage layer"),
            new Document("d3", "java platform search")
    );

    @Test
    void tfIdfRanksMatchingDocumentFirst() {
        TfidfVectorSearchAlgorithm algorithm =
                new TfidfVectorSearchAlgorithm();

        VectorSearchResponse response = algorithm.search(
                "java search",
                DOCUMENTS,
                2
        );

        assertEquals(VectorSearchAlgorithmIds.TF_IDF, response.algorithmId());
        assertEquals("d1", response.hits().get(0).document().id());
        assertTrue(response.hits().get(0).score() > 0.0);
    }

    @Test
    void hashingFindsLexicallySimilarDocument() {
        HashingVectorSearchAlgorithm algorithm =
                new HashingVectorSearchAlgorithm();

        VectorSearchResponse response = algorithm.search(
                "java search",
                DOCUMENTS,
                3
        );

        assertEquals(VectorSearchAlgorithmIds.HASHING, response.algorithmId());
        assertEquals("d1", response.hits().get(0).document().id());
    }

    @Test
    void serviceUsesDefaultAlgorithmWhenIdIsBlank() {
        BasicVectorSearchService service = new BasicVectorSearchService(
                new StubSearchService(DOCUMENTS),
                Map.of(
                        VectorSearchAlgorithmIds.TF_IDF,
                        new TfidfVectorSearchAlgorithm()
                ),
                VectorSearchAlgorithmIds.TF_IDF
        );

        VectorSearchResponse response = service.search(
                "java",
                " ",
                1
        );

        assertEquals(VectorSearchAlgorithmIds.TF_IDF, response.algorithmId());
        assertEquals(1, response.hits().size());
    }

    private static final class StubSearchService
            implements de.yuripetukhov.search.spi.search.SearchService {

        private final List<Document> documents;

        private StubSearchService(List<Document> documents) {
            this.documents = documents;
        }

        @Override
        public void index(Document document) {
            throw new UnsupportedOperationException();
        }

        @Override
        public de.yuripetukhov.search.api.indexing.BatchIndexingReport indexBatch(
                List<Document> documents,
                int parallelism
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public de.yuripetukhov.search.api.search.SearchResponse search(
                String query,
                de.yuripetukhov.search.api.search.SearchMode mode
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public de.yuripetukhov.search.api.search.RankedSearchResponse searchTopK(
                String query,
                int limit
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Document> documents() {
            return documents;
        }

        @Override
        public de.yuripetukhov.search.api.storage.SearchStorageReport save() {
            throw new UnsupportedOperationException();
        }
    }
}
