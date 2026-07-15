package de.yuripetukhov.search.plugins.ui.web;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

final class WebTestHttp {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private WebTestHttp() {
    }

    static HttpClient client() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    static HttpResponse<String> get(
            HttpClient client,
            WebServer server,
            String path
    ) throws IOException, InterruptedException {
        return client.send(
                HttpRequest.newBuilder(uri(server, path))
                        .timeout(REQUEST_TIMEOUT)
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
    }

    static HttpResponse<String> postForm(
            HttpClient client,
            WebServer server,
            String path,
            Map<String, String> fields
    ) throws IOException, InterruptedException {
        return client.send(
                formRequest(server, path, fields),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
    }

    static CompletableFuture<HttpResponse<String>> postFormAsync(
            HttpClient client,
            WebServer server,
            String path,
            Map<String, String> fields
    ) {
        return client.sendAsync(
                formRequest(server, path, fields),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
    }

    static HttpResponse<String> postEmpty(
            HttpClient client,
            WebServer server,
            String path
    ) throws IOException, InterruptedException {
        return client.send(
                HttpRequest.newBuilder(uri(server, path))
                        .timeout(REQUEST_TIMEOUT)
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
    }

    static CompletableFuture<HttpResponse<String>> postMultipartAsync(
            HttpClient client,
            WebServer server,
            String path,
            String filename,
            String content,
            int parallelism
    ) {
        String boundary = "----mse-test-" + UUID.randomUUID();
        String body = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"parallelism\""
                + "\r\n\r\n"
                + parallelism + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; "
                + "filename=\"" + filename + "\"\r\n"
                + "Content-Type: text/tab-separated-values; charset=UTF-8"
                + "\r\n\r\n"
                + content + "\r\n"
                + "--" + boundary + "--\r\n";

        HttpRequest request = HttpRequest.newBuilder(uri(server, path))
                .timeout(REQUEST_TIMEOUT)
                .header(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary
                )
                .POST(HttpRequest.BodyPublishers.ofString(
                        body,
                        StandardCharsets.UTF_8
                ))
                .build();

        return client.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
    }

    private static HttpRequest formRequest(
            WebServer server,
            String path,
            Map<String, String> fields
    ) {
        String body = fields.entrySet()
                .stream()
                .map(entry -> encode(entry.getKey())
                        + "="
                        + encode(entry.getValue()))
                .collect(Collectors.joining("&"));

        return HttpRequest.newBuilder(uri(server, path))
                .timeout(REQUEST_TIMEOUT)
                .header(
                        "Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8"
                )
                .POST(HttpRequest.BodyPublishers.ofString(
                        body,
                        StandardCharsets.UTF_8
                ))
                .build();
    }

    private static URI uri(WebServer server, String path) {
        return server.baseUri().resolve(path);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
