package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.storage.SearchStorageReport;
import de.yuripetukhov.search.spi.search.SearchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebApiConcurrencyTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void servesMultipleHttpReadRequestsConcurrently() throws Exception {
        int requestCount = 8;
        ConcurrentReadProbeSearchService searchService =
                new ConcurrentReadProbeSearchService(requestCount);
        HttpClient client = WebTestHttp.client();

        try (var server = WebApiTestSupport.server(searchService)) {
            server.start();

            List<CompletableFuture<HttpResponse<String>>> responses =
                    new ArrayList<>();

            for (int index = 0; index < requestCount / 2; index++) {
                responses.add(WebTestHttp.postFormAsync(
                        client,
                        server,
                        "/api/search/boolean",
                        Map.of(
                                "query", "concurrent boolean " + index,
                                "mode", "AND"
                        )
                ));
                responses.add(WebTestHttp.postFormAsync(
                        client,
                        server,
                        "/api/search/ranked",
                        Map.of(
                                "query", "concurrent ranked " + index,
                                "limit", "5"
                        )
                ));
            }

            try {
                assertTrue(
                        searchService.awaitAllEntered(5, TimeUnit.SECONDS),
                        "HTTP handlers did not enter the service concurrently"
                );
                assertTrue(
                        searchService.maximumActiveReads() >= 2,
                        "Expected at least two simultaneous read operations"
                );
            } finally {
                searchService.releaseReads();
            }

            CompletableFuture.allOf(
                    responses.toArray(CompletableFuture[]::new)
            ).get(10, TimeUnit.SECONDS);

            for (CompletableFuture<HttpResponse<String>> response :
                    responses) {
                assertEquals(200, response.join().statusCode());
            }
        }
    }

    @Test
    void searchWaitsForBatchIndexingAndSeesCompleteState()
            throws Exception {
        String blockingMarker = "block-indexing";
        var analysisService =
                new WebApiTestSupport.BlockingTextAnalysisService(
                        blockingMarker
                );
        HttpClient client = WebTestHttp.client();

        try (var service = WebApiTestSupport.service(
                temporaryDirectory.resolve("concurrent-state.bin"),
                false,
                analysisService
        );
             var server = WebApiTestSupport.server(
                     service.searchService()
             )) {

            server.start();

            HttpResponse<String> seed = WebTestHttp.postForm(
                    client,
                    server,
                    "/api/documents",
                    Map.of(
                            "documentId", "existing",
                            "text", "sentinel existing document"
                    )
            );
            assertEquals(200, seed.statusCode());

            StringBuilder tsv = new StringBuilder();
            for (int index = 0; index < 20; index++) {
                tsv.append("batch-")
                        .append(index)
                        .append('\t')
                        .append("sentinel ")
                        .append(blockingMarker)
                        .append(" document ")
                        .append(index)
                        .append('\n');
            }

            CompletableFuture<HttpResponse<String>> importRequest =
                    WebTestHttp.postMultipartAsync(
                            client,
                            server,
                            "/api/documents/import",
                            "documents.tsv",
                            tsv.toString(),
                            4
                    );

            assertTrue(
                    analysisService.awaitStarted(5, TimeUnit.SECONDS),
                    "Batch indexing did not reach the blocking analyzer"
            );

            CompletableFuture<HttpResponse<String>> searchRequest =
                    WebTestHttp.postFormAsync(
                            client,
                            server,
                            "/api/search/boolean",
                            Map.of(
                                    "query", "sentinel",
                                    "mode", "AND"
                            )
                    );

            try {
                Thread.sleep(250L);
                assertFalse(
                        searchRequest.isDone(),
                        "Search completed while the batch write lock was held"
                );
            } finally {
                analysisService.release();
            }

            HttpResponse<String> importResponse = importRequest.get(
                    10,
                    TimeUnit.SECONDS
            );
            HttpResponse<String> searchResponse = searchRequest.get(
                    10,
                    TimeUnit.SECONDS
            );

            assertEquals(200, importResponse.statusCode());
            assertTrue(importResponse.body().contains(
                    "\"documentCount\":20"
            ));

            assertEquals(200, searchResponse.statusCode());
            assertTrue(searchResponse.body().contains(
                    "\"hitCount\":21"
            ));
        } finally {
            analysisService.release();
        }
    }

    private static final class ConcurrentReadProbeSearchService
            implements SearchService {

        private final CountDownLatch allEntered;
        private final CountDownLatch release = new CountDownLatch(1);
        private final AtomicInteger activeReads = new AtomicInteger();
        private final AtomicInteger maximumActiveReads = new AtomicInteger();

        private ConcurrentReadProbeSearchService(int expectedReads) {
            allEntered = new CountDownLatch(expectedReads);
        }

        @Override
        public void index(Document document) {
            throw new UnsupportedOperationException();
        }

        @Override
        public BatchIndexingReport indexBatch(
                List<Document> documents,
                int parallelism
        ) {
            throw new UnsupportedOperationException();
        }

        @Override
        public SearchResponse search(String query, SearchMode mode) {
            enterRead();
            return new SearchResponse(
                    query,
                    mode,
                    List.of(query),
                    List.of()
            );
        }

        @Override
        public RankedSearchResponse searchTopK(
                String query,
                int limit
        ) {
            enterRead();
            return new RankedSearchResponse(
                    query,
                    List.of(query),
                    limit,
                    List.of()
            );
        }

        @Override
        public List<Document> documents() {
            return List.of();
        }

        @Override
        public SearchStorageReport save() {
            return new SearchStorageReport(0, "memory:test");
        }

        private void enterRead() {
            int active = activeReads.incrementAndGet();
            maximumActiveReads.accumulateAndGet(active, Math::max);
            allEntered.countDown();

            try {
                if (!release.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Timed out waiting to release concurrent reads"
                    );
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Interrupted while waiting in concurrent read probe",
                        exception
                );
            } finally {
                activeReads.decrementAndGet();
            }
        }

        boolean awaitAllEntered(long timeout, TimeUnit unit)
                throws InterruptedException {
            return allEntered.await(timeout, unit);
        }

        int maximumActiveReads() {
            return maximumActiveReads.get();
        }

        void releaseReads() {
            release.countDown();
        }
    }
}
