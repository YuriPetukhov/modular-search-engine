package de.yuripetukhov.search.core.source;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocument;
import de.yuripetukhov.search.api.source.SourceDocumentItem;
import de.yuripetukhov.search.api.source.SourceErrorItem;
import de.yuripetukhov.search.api.source.SourceScanError;
import de.yuripetukhov.search.api.source.SourceScanItem;
import de.yuripetukhov.search.api.source.SourceScanRequest;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.api.storage.SearchStorageReport;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;
import de.yuripetukhov.search.spi.source.SourceScan;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultSourceSyncServiceTest {

    @Test
    void streamsDocumentsInBoundedBatchesAndNamespacesIds() {
        SourceDescriptor descriptor = new SourceDescriptor(
                "wiki",
                "fake",
                Map.of()
        );
        CapturingSearchService searchService =
                new CapturingSearchService();
        List<SourceScanItem> items = List.of(
                document("wiki", "a", "Alpha", "first text"),
                new SourceErrorItem(new SourceScanError(
                        "wiki",
                        "line 2",
                        "broken row"
                )),
                document("wiki", "b", "", "second text"),
                document("wiki", "c", "Gamma", "third text")
        );

        DefaultSourceSyncService service =
                new DefaultSourceSyncService(
                        new InMemorySourceRegistry(List.of(descriptor)),
                        ignored -> provider(items),
                        searchService,
                        new SourceDocumentNormalizer(),
                        2
                );

        SourceSyncReport report = service.sync("wiki", 4);

        assertEquals(4, report.scannedCount());
        assertEquals(3, report.indexedCount());
        assertEquals(1, report.failedCount());
        assertEquals(2, report.batchCount());
        assertEquals(1, report.errors().size());
        assertEquals(2, searchService.batches.size());
        assertEquals(
                List.of("wiki:a", "wiki:b"),
                searchService.batches.get(0)
                        .stream()
                        .map(Document::id)
                        .toList()
        );
        assertEquals(
                List.of("wiki:c"),
                searchService.batches.get(1)
                        .stream()
                        .map(Document::id)
                        .toList()
        );
        assertEquals(
                "Alpha\nfirst text",
                searchService.batches.get(0).get(0).text()
        );
        assertEquals(
                "Alpha",
                searchService.batches.get(0).get(0).title()
        );
        assertEquals(
                URI.create("https://example.test/a"),
                searchService.batches.get(0).get(0).uri()
        );
        assertEquals(4, searchService.parallelismValues.get(0).intValue());
        assertEquals(report, service.lastReport("wiki").orElseThrow());
        assertTrue(service.sources().contains(descriptor));
    }

    @Test
    void rejectsUnknownSourceAndInvalidParallelism() {
        DefaultSourceSyncService service =
                new DefaultSourceSyncService(
                        new InMemorySourceRegistry(List.of()),
                        ignored -> provider(List.of()),
                        new CapturingSearchService(),
                        new SourceDocumentNormalizer(),
                        10
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.sync("missing", 1)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> service.sync(
                        new SourceDescriptor(
                                "source",
                                "fake",
                                Map.of()
                        ),
                        0
                )
        );
    }

    private SourceDocumentItem document(
            String sourceId,
            String externalId,
            String title,
            String content
    ) {
        return new SourceDocumentItem(
                new SourceDocument(
                        sourceId,
                        externalId,
                        URI.create("https://example.test/" + externalId),
                        title,
                        content,
                        "text/html",
                        Instant.parse("2026-01-01T00:00:00Z"),
                        "v1",
                        Map.of()
                )
        );
    }

    private DocumentSourceProvider provider(
            List<SourceScanItem> items
    ) {
        return new DocumentSourceProvider() {
            @Override
            public String typeId() {
                return "fake";
            }

            @Override
            public DocumentSource create(
                    SourceDescriptor descriptor
            ) {
                return new DocumentSource() {
                    @Override
                    public SourceDescriptor descriptor() {
                        return descriptor;
                    }

                    @Override
                    public SourceScan openScan(
                            SourceScanRequest request
                    ) {
                        return new ListSourceScan(items);
                    }
                };
            }
        };
    }

    private static final class ListSourceScan
            implements SourceScan {

        private final List<SourceScanItem> items;
        private int index;

        private ListSourceScan(List<SourceScanItem> items) {
            this.items = List.copyOf(items);
        }

        @Override
        public boolean hasNext() {
            return index < items.size();
        }

        @Override
        public SourceScanItem next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }

            return items.get(index++);
        }
    }

    private static final class CapturingSearchService
            implements SearchService {

        private final List<List<Document>> batches =
                new ArrayList<>();
        private final List<Integer> parallelismValues =
                new ArrayList<>();

        @Override
        public void index(Document document) {
            throw new UnsupportedOperationException();
        }

        @Override
        public BatchIndexingReport indexBatch(
                List<Document> documents,
                int parallelism
        ) {
            batches.add(List.copyOf(documents));
            parallelismValues.add(parallelism);

            return new BatchIndexingReport(
                    documents.size(),
                    parallelism,
                    Math.min(parallelism, documents.size()),
                    Math.min(parallelism, documents.size()),
                    10L,
                    20L,
                    30L,
                    60L
            );
        }

        @Override
        public SearchResponse search(
                String query,
                SearchMode mode
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public RankedSearchResponse searchTopK(
                String query,
                int limit
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Document> documents() {
            return List.of();
        }

        @Override
        public SearchStorageReport save() {
            throw new UnsupportedOperationException();
        }
    }
}
