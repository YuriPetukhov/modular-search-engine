package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.source.SourceSyncService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebSourceApiEndToEndTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void listsSynchronizesAndReportsConfiguredSource() throws Exception {
        HttpClient client = WebTestHttp.client();

        try (var service = WebApiTestSupport.service(
                temporaryDirectory.resolve("search-state.bin"),
                false
        )) {
            TestSourceSyncService sourceSyncService =
                    new TestSourceSyncService(service.searchService());

            try (var server = WebApiTestSupport.server(
                    service.searchService(),
                    sourceSyncService
            )) {
                server.start();

                HttpResponse<String> sources = WebTestHttp.get(
                        client,
                        server,
                        "/api/sources"
                );

                assertEquals(200, sources.statusCode());
                assertTrue(sources.body().contains(
                        "\"sourceId\":\"docs-site\""
                ));
                assertTrue(sources.body().contains(
                        "\"typeId\":\"sitemap\""
                ));
                assertTrue(sources.body().contains(
                        "https://docs.example.org/sitemap.xml"
                ));
                assertTrue(sources.body().contains(
                        "\"api-token\":\"********\""
                ));
                assertFalse(sources.body().contains("private-token"));
                assertTrue(sources.body().contains(
                        "\"lastReport\":null"
                ));

                HttpResponse<String> sync = WebTestHttp.postForm(
                        client,
                        server,
                        "/api/sources/docs-site/sync",
                        Map.of("parallelism", "3")
                );

                assertEquals(200, sync.statusCode());
                assertEquals(3, sourceSyncService.lastParallelism);
                assertTrue(sync.body().contains(
                        "\"successful\":true"
                ));
                assertTrue(sync.body().contains(
                        "\"scannedCount\":2"
                ));
                assertTrue(sync.body().contains(
                        "\"indexedCount\":2"
                ));

                HttpResponse<String> status = WebTestHttp.get(
                        client,
                        server,
                        "/api/sources"
                );

                assertEquals(200, status.statusCode());
                assertTrue(status.body().contains(
                        "\"lastReport\":{"
                ));
                assertTrue(status.body().contains(
                        "\"batchCount\":1"
                ));

                HttpResponse<String> search = WebTestHttp.postForm(
                        client,
                        server,
                        "/api/search/boolean",
                        Map.of(
                                "query", "incremental sitemap",
                                "mode", "AND"
                        )
                );

                assertEquals(200, search.statusCode());
                assertTrue(search.body().contains(
                        "\"id\":\"docs-site:guide\""
                ));
                assertTrue(search.body().contains(
                        "\"title\":\"Incremental Sitemap Guide\""
                ));
                assertTrue(search.body().contains(
                        "\"uri\":\"https://docs.example.org/guide\""
                ));
                assertTrue(search.body().contains(
                        "\"snippet\":\"Incremental sitemap synchronization guide\""
                ));

                HttpResponse<String> invalid = WebTestHttp.postForm(
                        client,
                        server,
                        "/api/sources/docs-site/sync",
                        Map.of("parallelism", "0")
                );

                assertEquals(400, invalid.statusCode());
                assertTrue(invalid.body().contains("\"error\":"));
            }
        }
    }

    private static final class TestSourceSyncService
            implements SourceSyncService {

        private final SearchService searchService;
        private final SourceDescriptor descriptor = new SourceDescriptor(
                "docs-site",
                "sitemap",
                Map.of(
                        "url",
                        "https://docs.example.org/sitemap.xml",
                        "allowed-hosts",
                        "docs.example.org",
                        "api-token",
                        "private-token"
                )
        );

        private volatile SourceSyncReport lastReport;
        private volatile int lastParallelism;

        private TestSourceSyncService(SearchService searchService) {
            this.searchService = searchService;
        }

        @Override
        public List<SourceDescriptor> sources() {
            return List.of(descriptor);
        }

        @Override
        public SourceSyncReport sync(
                String sourceId,
                int parallelism
        ) {
            if (!descriptor.sourceId().equals(sourceId)) {
                throw new IllegalArgumentException(
                        "Unknown document source: " + sourceId
                );
            }

            lastParallelism = parallelism;
            BatchIndexingReport batch = searchService.indexBatch(
                    List.of(
                            new Document(
                                    "docs-site:guide",
                                    "Incremental Sitemap Guide\n"
                                            + "Incremental sitemap synchronization guide",
                                    "Incremental Sitemap Guide",
                                    URI.create(
                                            "https://docs.example.org/guide"
                                    )
                            ),
                            new Document(
                                    "docs-site:api",
                                    "Search API Reference\n"
                                            + "Search API and BM25 ranking reference",
                                    "Search API Reference",
                                    URI.create(
                                            "https://docs.example.org/api"
                                    )
                            )
                    ),
                    parallelism
            );

            lastReport = new SourceSyncReport(
                    sourceId,
                    2,
                    batch.documentCount(),
                    0,
                    0,
                    1,
                    batch.analysisNanos(),
                    batch.mergeNanos(),
                    batch.saveNanos(),
                    batch.totalNanos(),
                    List.of()
            );
            return lastReport;
        }

        @Override
        public SourceSyncReport sync(
                SourceDescriptor descriptor,
                int parallelism
        ) {
            return sync(descriptor.sourceId(), parallelism);
        }

        @Override
        public Optional<SourceSyncReport> lastReport(String sourceId) {
            if (!descriptor.sourceId().equals(sourceId)) {
                return Optional.empty();
            }
            return Optional.ofNullable(lastReport);
        }
    }
}
