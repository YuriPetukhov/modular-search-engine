package de.yuripetukhov.search.plugins.statistics;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorpusStatisticsAlgorithmsTest {

    private static final List<Document> DOCUMENTS = List.of(
            new Document("d1", "java search engine"),
            new Document("d2", "java platform search")
    );

    @Test
    void exactAlgorithmCountsTermFrequencies() {
        ExactCorpusStatisticsAlgorithm algorithm =
                new ExactCorpusStatisticsAlgorithm();

        CorpusStatisticsResponse response = algorithm.analyze(
                DOCUMENTS,
                3
        );

        assertEquals(CorpusStatisticsAlgorithmIds.EXACT, response.algorithmId());
        assertEquals(2, response.documentCount());
        assertEquals(6, response.totalTokenCount());
        assertEquals(4, response.uniqueTermEstimate());
        assertEquals("java", response.topTerms().get(0).term());
        assertEquals(2L, response.topTerms().get(0).count());
    }

    @Test
    void sketchAlgorithmEstimatesCorpusStatistics() {
        SketchCorpusStatisticsAlgorithm algorithm =
                new SketchCorpusStatisticsAlgorithm();

        CorpusStatisticsResponse response = algorithm.analyze(
                DOCUMENTS,
                3
        );

        assertEquals(CorpusStatisticsAlgorithmIds.SKETCH, response.algorithmId());
        assertEquals(2, response.documentCount());
        assertEquals(6, response.totalTokenCount());
        assertTrue(response.uniqueTermEstimate() >= 3);
        assertEquals("java", response.topTerms().get(0).term());
    }

    @Test
    void serviceDelegatesToSelectedAlgorithm() {
        BasicCorpusStatisticsService service =
                new BasicCorpusStatisticsService(
                        new StubSearchService(DOCUMENTS),
                        Map.of(
                                CorpusStatisticsAlgorithmIds.EXACT,
                                new ExactCorpusStatisticsAlgorithm()
                        ),
                        CorpusStatisticsAlgorithmIds.EXACT
                );

        CorpusStatisticsResponse response = service.analyze(null, 2);

        assertEquals(CorpusStatisticsAlgorithmIds.EXACT, response.algorithmId());
        assertEquals(2, response.topTerms().size());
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
