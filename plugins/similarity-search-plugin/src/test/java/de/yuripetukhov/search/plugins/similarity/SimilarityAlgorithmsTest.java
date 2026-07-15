package de.yuripetukhov.search.plugins.similarity;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.similarity.DocumentSimilarityScore;
import de.yuripetukhov.search.api.similarity.SimilaritySearchResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimilarityAlgorithmsTest {

    @Test
    void jaccardRanksMoreOverlappingDocumentsHigher() {
        JaccardTokenSimilarityAlgorithm algorithm =
                new JaccardTokenSimilarityAlgorithm();

        DocumentSimilarityScore similar = algorithm.compare(
                new Document("a", "java search engine"),
                new Document("b", "java search platform")
        );
        DocumentSimilarityScore different = algorithm.compare(
                new Document("a", "java search engine"),
                new Document("c", "database storage layer")
        );

        assertTrue(similar.score() > different.score());
        assertEquals(0.5, similar.score(), 0.001);
    }

    @Test
    void simHashTreatsIdenticalTextsAsFullySimilar() {
        SimHashDocumentSimilarityAlgorithm algorithm =
                new SimHashDocumentSimilarityAlgorithm();

        DocumentSimilarityScore score = algorithm.compare(
                new Document("a", "modular search engine"),
                new Document("b", "modular search engine")
        );

        assertEquals(1.0, score.score(), 0.001);
    }

    @Test
    void serviceReturnsPairsAboveMinimumScore() {
        SearchServiceStub searchService = new SearchServiceStub(
                List.of(
                        new Document("d1", "java search"),
                        new Document("d2", "java platform"),
                        new Document("d3", "database storage")
                )
        );

        BasicSimilaritySearchService service =
                new BasicSimilaritySearchService(
                        searchService,
                        Map.of(
                                SimilaritySearchAlgorithmIds.JACCARD,
                                new JaccardTokenSimilarityAlgorithm()
                        ),
                        SimilaritySearchAlgorithmIds.JACCARD
                );

        SimilaritySearchResponse response = service.search(
                SimilaritySearchAlgorithmIds.JACCARD,
                0.3,
                10
        );

        assertEquals(3, response.comparedPairCount());
        assertEquals(1, response.matchedPairCount());
        assertEquals(1, response.hits().size());
    }

    private static final class SearchServiceStub
            implements de.yuripetukhov.search.spi.search.SearchService {

        private final List<Document> documents;

        private SearchServiceStub(List<Document> documents) {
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
