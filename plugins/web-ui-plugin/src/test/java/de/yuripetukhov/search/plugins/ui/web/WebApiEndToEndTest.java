package de.yuripetukhov.search.plugins.ui.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebApiEndToEndTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void indexesSearchesSavesAndRestoresThroughHttp() throws Exception {
        Path snapshot = temporaryDirectory.resolve("search-state.bin");
        HttpClient client = WebTestHttp.client();

        try (var service = WebApiTestSupport.service(snapshot, false);
             var server = WebApiTestSupport.server(
                     service.searchService()
             )) {

            server.start();

            HttpResponse<String> status = WebTestHttp.get(
                    client,
                    server,
                    "/api/status"
            );

            assertEquals(200, status.statusCode());
            assertTrue(status.body().contains("\"documentCount\":0"));
            assertFalse(status.body().contains(
                    "\"baseUrl\":\"http://127.0.0.1:0\""
            ));

            assertIndexed(client, server, "d1", "Java search algorithms");
            assertIndexed(client, server, "d2", "Java collections");
            assertIndexed(client, server, "d3", "Search engine indexing");

            HttpResponse<String> andSearch = WebTestHttp.postForm(
                    client,
                    server,
                    "/api/search/boolean",
                    Map.of(
                            "query", "java algorithms",
                            "mode", "AND"
                    )
            );

            assertEquals(200, andSearch.statusCode());
            assertTrue(andSearch.body().contains("\"hitCount\":1"));
            assertTrue(andSearch.body().contains("\"id\":\"d1\""));

            HttpResponse<String> orSearch = WebTestHttp.postForm(
                    client,
                    server,
                    "/api/search/boolean",
                    Map.of(
                            "query", "java search",
                            "mode", "OR"
                    )
            );

            assertEquals(200, orSearch.statusCode());
            assertTrue(orSearch.body().contains("\"hitCount\":3"));

            HttpResponse<String> ranked = WebTestHttp.postForm(
                    client,
                    server,
                    "/api/search/ranked",
                    Map.of(
                            "query", "search algorithms",
                            "limit", "2"
                    )
            );

            assertEquals(200, ranked.statusCode());
            assertTrue(ranked.body().contains("\"limit\":2"));
            assertTrue(ranked.body().contains("\"id\":\"d1\""));

            HttpResponse<String> documents = WebTestHttp.get(
                    client,
                    server,
                    "/api/documents?offset=0&limit=10"
            );

            assertEquals(200, documents.statusCode());
            assertTrue(documents.body().contains("\"total\":3"));
            assertTrue(documents.body().contains("\"id\":\"d3\""));

            HttpResponse<String> invalid = WebTestHttp.postForm(
                    client,
                    server,
                    "/api/search/ranked",
                    Map.of(
                            "query", "search",
                            "limit", "0"
                    )
            );

            assertEquals(400, invalid.statusCode());
            assertTrue(invalid.body().contains("\"error\":"));

            HttpResponse<String> save = WebTestHttp.postEmpty(
                    client,
                    server,
                    "/api/storage/save"
            );

            assertEquals(200, save.statusCode());
            assertTrue(save.body().contains("\"documentCount\":3"));
            assertTrue(Files.exists(snapshot));
            assertTrue(Files.size(snapshot) > 0L);
        }

        try (var restoredService = WebApiTestSupport.service(
                snapshot,
                true
        );
             var restoredServer = WebApiTestSupport.server(
                     restoredService.searchService()
             )) {

            restoredServer.start();

            HttpResponse<String> documents = WebTestHttp.get(
                    client,
                    restoredServer,
                    "/api/documents?offset=0&limit=10"
            );

            assertEquals(200, documents.statusCode());
            assertTrue(documents.body().contains("\"total\":3"));
            assertTrue(documents.body().contains("\"id\":\"d1\""));
            assertTrue(documents.body().contains("\"id\":\"d2\""));
            assertTrue(documents.body().contains("\"id\":\"d3\""));

            HttpResponse<String> restoredSearch = WebTestHttp.postForm(
                    client,
                    restoredServer,
                    "/api/search/boolean",
                    Map.of(
                            "query", "java algorithms",
                            "mode", "AND"
                    )
            );

            assertEquals(200, restoredSearch.statusCode());
            assertTrue(restoredSearch.body().contains("\"hitCount\":1"));
            assertTrue(restoredSearch.body().contains("\"id\":\"d1\""));

            HttpResponse<String> restoredRanked = WebTestHttp.postForm(
                    client,
                    restoredServer,
                    "/api/search/ranked",
                    Map.of(
                            "query", "search algorithms",
                            "limit", "2"
                    )
            );

            assertEquals(200, restoredRanked.statusCode());
            assertTrue(restoredRanked.body().contains("\"id\":\"d1\""));
        }
    }

    private void assertIndexed(
            HttpClient client,
            WebServer server,
            String documentId,
            String text
    ) throws Exception {
        HttpResponse<String> response = WebTestHttp.postForm(
                client,
                server,
                "/api/documents",
                Map.of(
                        "documentId", documentId,
                        "text", text
                )
        );

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains(
                "\"id\":\"" + documentId + "\""
        ));
    }
}
