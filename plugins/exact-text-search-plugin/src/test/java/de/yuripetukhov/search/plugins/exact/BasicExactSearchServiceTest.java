package de.yuripetukhov.search.plugins.exact;

import de.yuripetukhov.search.api.exact.ExactSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasicExactSearchServiceTest {

    @Test
    void returnsHitsWithSnippetsForMatchingDocuments() {
        BasicExactSearchService service = new BasicExactSearchService(
                new StubSearchService(List.of(
                        new Document(
                                "d1",
                                "The modular search engine supports exact lookup"
                        )
                )),
                Map.of(
                        ExactSearchAlgorithmIds.NAIVE,
                        new NaiveExactTextSearchAlgorithm()
                ),
                ExactSearchAlgorithmIds.NAIVE
        );

        ExactSearchResponse response = service.search(
                "search",
                null,
                false,
                5
        );

        assertEquals(1, response.matchedDocumentCount());
        assertEquals(1, response.hits().size());
        assertTrue(response.hits().get(0).snippet().contains("search"));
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
