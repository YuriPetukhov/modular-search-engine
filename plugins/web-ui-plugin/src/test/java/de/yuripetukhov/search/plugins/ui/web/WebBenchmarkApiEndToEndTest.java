package de.yuripetukhov.search.plugins.ui.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebBenchmarkApiEndToEndTest {

    @TempDir
    Path projectRoot;

    @Test
    void exposesPersistedJmhResultsThroughHttp() throws Exception {
        Path resultFile = projectRoot.resolve(
                "runtime/benchmark-results/boolean-jmh-quick.json"
        );
        Files.createDirectories(resultFile.getParent());
        Files.writeString(
                resultFile,
                "[{\"benchmark\":\"sample\","
                        + "\"primaryMetric\":{"
                        + "\"score\":1.25,"
                        + "\"scoreUnit\":\"us/op\"}}]",
                StandardCharsets.UTF_8
        );

        try (WebApiTestSupport.ServiceFixture fixture =
                     WebApiTestSupport.service(
                             projectRoot.resolve("search-index.bin"),
                             false
                     );
             WebServer server = WebApiTestSupport.server(
                     fixture.searchService(),
                     projectRoot,
                     true
             )) {
            server.start();
            HttpClient client = WebTestHttp.client();

            HttpResponse<String> response = WebTestHttp.get(
                    client,
                    server,
                    "/api/benchmarks"
            );

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains(
                    "\"taskId\":\"boolean-jmh-quick\""
            ));
            assertTrue(response.body().contains(
                    "\"results\":[{\"benchmark\":\"sample\""
            ));
        }
    }
}
