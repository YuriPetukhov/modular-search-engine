package de.yuripetukhov.search.plugins.context;

import de.yuripetukhov.search.api.context.ContextSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasicContextSearchServiceTest {

    @Test
    void buildsContextSnippetsAroundMatches() {
        SearchService searchService = new StubSearchService(List.of(
                new Document(
                        "d1",
                        "The quick brown fox jumps over the lazy dog"
                )
        ));

        ExactTextSearchAlgorithm algorithm = (text, pattern, caseSensitive) ->
                List.of(text.indexOf(pattern));

        BasicContextSearchService service = new BasicContextSearchService(
                searchService,
                Map.of("naive", algorithm),
                "naive"
        );

        ContextSearchResponse response = service.search(
                "fox",
                null,
                true,
                2,
                5
        );

        assertEquals(1, response.matchedDocumentCount());
        assertEquals(1, response.totalMatchCount());
        assertEquals(1, response.hits().size());
        assertTrue(response.hits().get(0).snippet().contains("fox"));
        assertEquals("fox", response.hits().get(0).match());
    }

    private static final class StubSearchService implements SearchService {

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
