package de.yuripetukhov.search.plugins.source.sitemap;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocument;
import de.yuripetukhov.search.api.source.SourceDocumentItem;
import de.yuripetukhov.search.api.source.SourceErrorItem;
import de.yuripetukhov.search.api.source.SourceScanItem;
import de.yuripetukhov.search.api.source.SourceScanRequest;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.SourceScan;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SitemapDocumentSourceProviderTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void scansSitemapIndexAndExtractsHtmlDocuments() throws Exception {
        server = startServer();
        URI baseUri = baseUri();

        addText(
                "/sitemap.xml",
                "application/xml",
                """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <sitemapindex xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                          <sitemap>
                            <loc>%schild.xml</loc>
                          </sitemap>
                        </sitemapindex>
                        """.formatted(baseUri)
        );
        addText(
                "/child.xml",
                "application/xml",
                """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                          <url>
                            <loc>%sdoc-1</loc>
                            <lastmod>2026-06-30</lastmod>
                          </url>
                          <url><loc>%sdoc-2</loc></url>
                          <url><loc>%sbinary</loc></url>
                        </urlset>
                        """.formatted(baseUri, baseUri, baseUri)
        );
        addHtml(
                "/doc-1",
                """
                        <html>
                          <head><title>Search Architecture</title></head>
                          <body>
                            <nav>Navigation noise</nav>
                            <main>
                              <h1>Search Architecture</h1>
                              <p>Inverted index and BM25 ranking.</p>
                            </main>
                          </body>
                        </html>
                        """,
                Map.of("ETag", "\"doc-1-v1\"")
        );
        addHtml(
                "/doc-2",
                """
                        <html>
                          <body>
                            <article>
                              <h1>Parallel Indexing</h1>
                              <p>Local segments are merged after analysis.</p>
                            </article>
                          </body>
                        </html>
                        """,
                Map.of()
        );
        addText(
                "/binary",
                "application/pdf",
                "%PDF-test"
        );

        SourceDescriptor descriptor = descriptor(
                baseUri.resolve("sitemap.xml"),
                Map.of()
        );
        SitemapDocumentSourceProvider provider =
                new SitemapDocumentSourceProvider();

        List<SourceScanItem> items;
        try (DocumentSource source = provider.create(descriptor);
             SourceScan scan = source.openScan(
                     SourceScanRequest.fullScan()
             )) {
            items = readAll(scan);
        }

        assertEquals(3, items.size());

        SourceDocument first = assertInstanceOf(
                SourceDocumentItem.class,
                items.get(0)
        ).document();
        SourceDocument second = assertInstanceOf(
                SourceDocumentItem.class,
                items.get(1)
        ).document();
        SourceErrorItem error = assertInstanceOf(
                SourceErrorItem.class,
                items.get(2)
        );

        assertEquals("docs", first.sourceId());
        assertEquals(baseUri.resolve("doc-1"), first.uri());
        assertEquals(
                baseUri.resolve("doc-1").toString(),
                first.externalId()
        );
        assertEquals("Search Architecture", first.title());
        assertTrue(first.content().contains("BM25 ranking"));
        assertEquals("\"doc-1-v1\"", first.version());
        assertEquals("text/html", first.mediaType());
        assertEquals(
                "2026-06-30",
                first.metadata().get("sitemap.lastmod")
        );

        assertEquals("Parallel Indexing", second.title());
        assertTrue(second.content().contains("Local segments"));
        assertTrue(error.error().message().contains(
                "Unsupported page content type"
        ));
    }

    @Test
    void supportsGzipAndLimitsNumberOfPages() throws Exception {
        server = startServer();
        URI baseUri = baseUri();
        byte[] compressed = gzip("""
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                  <url><loc>%sfirst</loc></url>
                  <url><loc>%ssecond</loc></url>
                </urlset>
                """.formatted(baseUri, baseUri));

        server.createContext("/sitemap.xml.gz", exchange -> {
            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/gzip"
            );
            exchange.sendResponseHeaders(200, compressed.length);
            exchange.getResponseBody().write(compressed);
            exchange.close();
        });
        addHtml(
                "/first",
                "<html><body><main>First searchable page</main></body></html>",
                Map.of()
        );
        addHtml(
                "/second",
                "<html><body><main>Second searchable page</main></body></html>",
                Map.of()
        );

        SourceDescriptor descriptor = descriptor(
                baseUri.resolve("sitemap.xml.gz"),
                Map.of("max-pages", "1")
        );

        List<SourceScanItem> items;
        try (DocumentSource source =
                     new SitemapDocumentSourceProvider()
                             .create(descriptor);
             SourceScan scan = source.openScan(
                     SourceScanRequest.fullScan()
             )) {
            items = readAll(scan);
        }

        assertEquals(1, items.size());
        SourceDocument document = assertInstanceOf(
                SourceDocumentItem.class,
                items.get(0)
        ).document();
        assertEquals(baseUri.resolve("first"), document.uri());
    }


    @Test
    void ignoresExtensionLocElementsInsideUrlEntries() {
        SitemapParseResult result = new SitemapXmlParser().parse(
                """
                        <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9"
                                xmlns:image="http://www.google.com/schemas/sitemap-image/1.1">
                          <url>
                            <loc>https://docs.example.org/page</loc>
                            <image:image>
                              <image:loc>https://docs.example.org/image.png</image:loc>
                            </image:image>
                          </url>
                        </urlset>
                        """.getBytes(StandardCharsets.UTF_8),
                URI.create("https://docs.example.org/sitemap.xml")
        );

        assertEquals(1, result.pages().size());
        assertEquals(
                URI.create("https://docs.example.org/page"),
                result.pages().get(0).uri()
        );
    }

    @Test
    void rejectsSitemapHostOutsideAllowedHosts() {
        SourceDescriptor descriptor = new SourceDescriptor(
                "docs",
                "sitemap",
                Map.of(
                        "url",
                        "https://docs.example.org/sitemap.xml",
                        "allowed-hosts",
                        "other.example.org"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new SitemapDocumentSourceProvider()
                        .create(descriptor)
        );
    }

    private SourceDescriptor descriptor(
            URI sitemapUri,
            Map<String, String> additionalProperties
    ) {
        Map<String, String> properties = new java.util.LinkedHashMap<>();
        properties.put("url", sitemapUri.toString());
        properties.put("allowed-hosts", sitemapUri.getHost());
        properties.put("request-timeout-seconds", "5");
        properties.put("max-pages", "100");
        properties.putAll(additionalProperties);

        return new SourceDescriptor(
                "docs",
                "sitemap",
                properties
        );
    }

    private HttpServer startServer() throws IOException {
        HttpServer result = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        result.start();
        return result;
    }

    private URI baseUri() {
        return URI.create(
                "http://127.0.0.1:"
                        + server.getAddress().getPort()
                        + "/"
        );
    }

    private void addHtml(
            String path,
            String html,
            Map<String, String> headers
    ) {
        server.createContext(path, exchange -> {
            for (Map.Entry<String, String> header : headers.entrySet()) {
                exchange.getResponseHeaders().set(
                        header.getKey(),
                        header.getValue()
                );
            }
            writeResponse(exchange, "text/html; charset=UTF-8", html);
        });
    }

    private void addText(
            String path,
            String contentType,
            String body
    ) {
        server.createContext(
                path,
                exchange -> writeResponse(
                        exchange,
                        contentType,
                        body
                )
        );
    }

    private void writeResponse(
            HttpExchange exchange,
            String contentType,
            String body
    ) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set(
                "Content-Type",
                contentType
        );
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private byte[] gzip(String value) throws IOException {
        java.io.ByteArrayOutputStream output =
                new java.io.ByteArrayOutputStream();

        try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
            gzip.write(value.getBytes(StandardCharsets.UTF_8));
        }

        return output.toByteArray();
    }

    private List<SourceScanItem> readAll(SourceScan scan) {
        List<SourceScanItem> items = new ArrayList<>();

        while (scan.hasNext()) {
            items.add(scan.next());
        }

        return items;
    }
}
