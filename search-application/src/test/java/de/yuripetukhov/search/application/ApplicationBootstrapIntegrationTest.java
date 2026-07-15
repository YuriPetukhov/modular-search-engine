package de.yuripetukhov.search.application;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.container.api.ComponentKey;
import de.yuripetukhov.search.container.api.ContainerException;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.source.SourceComponents;
import de.yuripetukhov.search.spi.source.SourceSyncService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationBootstrapIntegrationTest {

    private static final List<String> REQUIRED_PLUGIN_MODULES =
            List.of(
                    "basic-tokenizer-plugin",
                    "basic-text-analysis-plugin",
                    "parallel-segment-indexing-plugin",
                    "sorted-inverted-index-plugin",
                    "term-statistics-index-plugin",
                    "bm25-ranking-plugin",
                    "bounded-priority-queue-top-k-plugin",
                    "binary-search-state-store-plugin",
                    "basic-search-service-plugin",
                    "tsv-document-source-plugin",
                    "sitemap-document-source-plugin"
            );

    @TempDir
    Path temporaryDirectory;

    @Test
    void rejectsInvalidBm25SettingsWhenSearchServiceIsResolved()
            throws Exception {

        Path projectRoot = findProjectRoot();
        Path pluginsDirectory =
                temporaryDirectory.resolve("plugins");
        Path snapshotPath =
                temporaryDirectory.resolve("search-index.bin");
        Path sourcePath =
                temporaryDirectory.resolve("documents.tsv");

        Files.createDirectories(pluginsDirectory);
        writeSourceDocuments(sourcePath);

        for (String moduleName : REQUIRED_PLUGIN_MODULES) {
            buildPluginJar(
                    projectRoot,
                    moduleName,
                    pluginsDirectory.resolve(
                            moduleName + ".jar"
                    )
            );
        }

        Properties properties = baseConfiguration(
                pluginsDirectory,
                snapshotPath
        );
        properties.setProperty(
                "document.sources",
                "integration-tsv"
        );
        properties.setProperty(
                "document.source.integration-tsv.type",
                "tsv"
        );
        properties.setProperty(
                "document.source.integration-tsv.path",
                portablePath(sourcePath)
        );
        properties.setProperty("ranking.bm25.k1", "-1");
        properties.setProperty("ranking.bm25.b", "2");

        Path configurationPath = storeConfiguration(
                properties,
                "invalid-bm25.properties"
        );

        ApplicationBootstrap bootstrap =
                new ApplicationBootstrap(
                        new ApplicationConfigurationReader(),
                        new ContainerProviderResolver(),
                        new PluginManagementProviderResolver()
                );

        try (ApplicationRuntime runtime =
                     bootstrap.start(configurationPath)) {

            ContainerException failure = assertThrows(
                    ContainerException.class,
                    () -> resolveSearchService(runtime)
            );

            assertTrue(
                    failure.getCause() instanceof IllegalArgumentException
            );
        }
    }

    @Test
    void bootstrapsRealPluginJarsAndRestoresSavedSearchState()
            throws Exception {

        Path projectRoot = findProjectRoot();
        Path pluginsDirectory =
                temporaryDirectory.resolve("plugins");
        Path snapshotPath =
                temporaryDirectory.resolve("search-index.bin");
        Path sourcePath =
                temporaryDirectory.resolve("documents.tsv");

        Files.createDirectories(pluginsDirectory);
        writeSourceDocuments(sourcePath);

        for (String moduleName : REQUIRED_PLUGIN_MODULES) {
            buildPluginJar(
                    projectRoot,
                    moduleName,
                    pluginsDirectory.resolve(
                            moduleName + ".jar"
                    )
            );
        }

        Path configurationPath = writeConfiguration(
                pluginsDirectory,
                snapshotPath,
                sourcePath
        );

        ApplicationBootstrap bootstrap =
                new ApplicationBootstrap(
                        new ApplicationConfigurationReader(),
                        new ContainerProviderResolver(),
                        new PluginManagementProviderResolver()
                );

        try (ApplicationRuntime runtime =
                     bootstrap.start(configurationPath)) {

            assertEquals(
                    REQUIRED_PLUGIN_MODULES.size(),
                    runtime.pluginCatalog().plugins().size()
            );

            SearchService searchService = resolveSearchService(
                    runtime
            );
            SourceSyncService sourceSyncService =
                    resolveSourceSyncService(runtime);

            assertEquals(
                    3,
                    sourceSyncService.sync("integration-tsv", 2)
                            .indexedCount()
            );

            assertEquals(
                    List.of("integration-tsv:d1"),
                    searchService.search(
                                    "java algorithms",
                                    SearchMode.AND
                            )
                            .hits()
                            .stream()
                            .map(hit -> hit.document().id())
                            .toList()
            );
            assertEquals(
                    List.of(
                            "integration-tsv:d1",
                            "integration-tsv:d2",
                            "integration-tsv:d3"
                    ),
                    searchService.search(
                                    "java algorithms",
                                    SearchMode.OR
                            )
                            .hits()
                            .stream()
                            .map(hit -> hit.document().id())
                            .toList()
            );
            assertEquals(
                    "integration-tsv:d1",
                    searchService.searchTopK(
                                    "java algorithms",
                                    3
                            )
                            .hits()
                            .get(0)
                            .document()
                            .id()
            );

            searchService.save();
            assertTrue(Files.isRegularFile(snapshotPath));
        }

        try (ApplicationRuntime restoredRuntime =
                     bootstrap.start(configurationPath)) {

            SearchService restoredSearchService =
                    resolveSearchService(restoredRuntime);

            assertEquals(
                    3,
                    restoredSearchService.documents().size()
            );
            assertEquals(
                    List.of("integration-tsv:d1"),
                    restoredSearchService.search(
                                    "java algorithms",
                                    SearchMode.AND
                            )
                            .hits()
                            .stream()
                            .map(hit -> hit.document().id())
                            .toList()
            );
            assertEquals(
                    "integration-tsv:d1",
                    restoredSearchService.searchTopK(
                                    "java algorithms",
                                    3
                            )
                            .hits()
                            .get(0)
                            .document()
                            .id()
            );
        }
    }


    @Test
    void bootstrapsSitemapPluginAndIndexesHttpDocuments()
            throws Exception {
        HttpServer sitemapServer = startSitemapServer();

        try {
            Path projectRoot = findProjectRoot();
            Path pluginsDirectory =
                    temporaryDirectory.resolve("sitemap-plugins");
            Path snapshotPath =
                    temporaryDirectory.resolve("sitemap-index.bin");

            Files.createDirectories(pluginsDirectory);

            for (String moduleName : REQUIRED_PLUGIN_MODULES) {
                buildPluginJar(
                        projectRoot,
                        moduleName,
                        pluginsDirectory.resolve(
                                moduleName + ".jar"
                        )
                );
            }

            URI baseUri = URI.create(
                    "http://127.0.0.1:"
                            + sitemapServer.getAddress().getPort()
                            + "/"
            );
            Path configurationPath = writeSitemapConfiguration(
                    pluginsDirectory,
                    snapshotPath,
                    baseUri.resolve("sitemap.xml")
            );

            ApplicationBootstrap bootstrap =
                    new ApplicationBootstrap(
                            new ApplicationConfigurationReader(),
                            new ContainerProviderResolver(),
                            new PluginManagementProviderResolver()
                    );

            try (ApplicationRuntime runtime =
                         bootstrap.start(configurationPath)) {
                SourceSyncService sourceSyncService =
                        resolveSourceSyncService(runtime);
                SearchService searchService = resolveSearchService(runtime);

                assertEquals(
                        2,
                        sourceSyncService.sync(
                                "integration-sitemap",
                                2
                        ).indexedCount()
                );
                assertEquals(
                        1,
                        searchService.search(
                                "modular sitemap",
                                SearchMode.AND
                        ).hitCount()
                );
                assertEquals(
                        1,
                        searchService.search(
                                "bm25 ranking",
                                SearchMode.AND
                        ).hitCount()
                );
                assertTrue(
                        searchService.documents()
                                .stream()
                                .allMatch(document -> document.id()
                                        .startsWith(
                                                "integration-sitemap:http"
                                        ))
                );
            }
        } finally {
            sitemapServer.stop(0);
        }
    }

    private SearchService resolveSearchService(
            ApplicationRuntime runtime
    ) {
        return runtime.container().resolve(
                ComponentKey.of(
                        SearchService.class,
                        "basic-search"
                )
        );
    }

    private SourceSyncService resolveSourceSyncService(
            ApplicationRuntime runtime
    ) {
        return runtime.container().resolve(
                ComponentKey.of(
                        SourceSyncService.class,
                        SourceComponents.SOURCE_SYNC_SERVICE_ID
                )
        );
    }

    private void writeSourceDocuments(Path sourcePath)
            throws IOException {
        Files.writeString(
                sourcePath,
                "# document-id<TAB>text\n"
                        + "d1\tJava Java algorithms and data structures\n"
                        + "d2\tJava collections and streams\n"
                        + "d3\tSearch algorithms use inverted indexes\n"
        );
    }

    private Path writeConfiguration(
            Path pluginsDirectory,
            Path snapshotPath,
            Path sourcePath
    ) throws IOException {
        Properties properties = baseConfiguration(
                pluginsDirectory,
                snapshotPath
        );
        properties.setProperty(
                "document.sources",
                "integration-tsv"
        );
        properties.setProperty(
                "document.source.integration-tsv.type",
                "tsv"
        );
        properties.setProperty(
                "document.source.integration-tsv.path",
                portablePath(sourcePath)
        );

        return storeConfiguration(
                properties,
                "application-integration.properties"
        );
    }

    private Path writeSitemapConfiguration(
            Path pluginsDirectory,
            Path snapshotPath,
            URI sitemapUri
    ) throws IOException {
        Properties properties = baseConfiguration(
                pluginsDirectory,
                snapshotPath
        );
        properties.setProperty(
                "document.sources",
                "integration-sitemap"
        );
        properties.setProperty(
                "document.source.integration-sitemap.type",
                "sitemap"
        );
        properties.setProperty(
                "document.source.integration-sitemap.url",
                sitemapUri.toString()
        );
        properties.setProperty(
                "document.source.integration-sitemap.allowed-hosts",
                sitemapUri.getHost()
        );
        properties.setProperty(
                "document.source.integration-sitemap.request-timeout-seconds",
                "5"
        );

        return storeConfiguration(
                properties,
                "application-sitemap-integration.properties"
        );
    }

    private Properties baseConfiguration(
            Path pluginsDirectory,
            Path snapshotPath
    ) {
        Properties properties = new Properties();

        properties.setProperty(
                "plugins.directory",
                portablePath(pluginsDirectory)
        );
        properties.setProperty(
                "application.entrypoint.id",
                "not-used-by-this-test"
        );
        properties.setProperty(
                "search.service.id",
                "basic-search"
        );
        properties.setProperty(
                "analysis.service.id",
                "basic-text-analysis"
        );
        properties.setProperty(
                "tokenizer.algorithm.id",
                "basic-tokenizer"
        );
        properties.setProperty(
                "batch.indexing.algorithm.id",
                "parallel-segments"
        );
        properties.setProperty(
                "index.algorithm.id",
                "sorted-inverted-index"
        );
        properties.setProperty(
                "ranking.index.id",
                "term-statistics-index"
        );
        properties.setProperty(
                "ranking.algorithm.id",
                "bm25"
        );
        properties.setProperty(
                "topk.algorithm.id",
                "bounded-priority-queue"
        );
        properties.setProperty(
                "storage.store.id",
                "binary-snapshot"
        );
        properties.setProperty(
                "storage.path",
                portablePath(snapshotPath)
        );
        properties.setProperty(
                "storage.load-on-start",
                "true"
        );
        properties.setProperty(
                "storage.auto-save",
                "false"
        );
        properties.setProperty(
                "indexing.executor.max-threads",
                "2"
        );
        properties.setProperty(
                "source.sync.batch-size",
                "2"
        );

        return properties;
    }

    private Path storeConfiguration(
            Properties properties,
            String filename
    ) throws IOException {
        Path configurationPath =
                temporaryDirectory.resolve(filename);

        try (OutputStream output =
                     Files.newOutputStream(configurationPath)) {
            properties.store(
                    output,
                    "Generated by integration test"
            );
        }

        return configurationPath;
    }

    private HttpServer startSitemapServer() throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );
        URI baseUri = URI.create(
                "http://127.0.0.1:"
                        + server.getAddress().getPort()
                        + "/"
        );

        server.createContext(
                "/sitemap.xml",
                exchange -> writeHttpResponse(
                        exchange,
                        "application/xml; charset=UTF-8",
                        """
                                <?xml version="1.0" encoding="UTF-8"?>
                                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                                  <url><loc>%sguide</loc></url>
                                  <url><loc>%sranking</loc></url>
                                </urlset>
                                """.formatted(baseUri, baseUri)
                )
        );
        server.createContext(
                "/guide",
                exchange -> writeHttpResponse(
                        exchange,
                        "text/html; charset=UTF-8",
                        """
                                <html><head><title>Modular Sitemap Guide</title></head>
                                <body><main>Configure and synchronize a document source.</main></body></html>
                                """
                )
        );
        server.createContext(
                "/ranking",
                exchange -> writeHttpResponse(
                        exchange,
                        "text/html; charset=UTF-8",
                        """
                                <html><head><title>BM25 Ranking</title></head>
                                <body><article>Ranking compares documents using term statistics.</article></body></html>
                                """
                )
        );
        server.start();
        return server;
    }

    private void writeHttpResponse(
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

    private String portablePath(Path path) {
        return path.toAbsolutePath()
                .normalize()
                .toString()
                .replace('\\', '/');
    }

    private void buildPluginJar(
            Path projectRoot,
            String moduleName,
            Path targetJar
    ) throws IOException {
        Path moduleDirectory = projectRoot
                .resolve("plugins")
                .resolve(moduleName);
        Path sourceDirectory = moduleDirectory
                .resolve("src/main/java");
        Path resourcesDirectory = moduleDirectory
                .resolve("src/main/resources");
        Path classesDirectory = temporaryDirectory
                .resolve("compiled")
                .resolve(moduleName);

        Files.createDirectories(classesDirectory);

        List<Path> sourceFiles;

        try (var paths = Files.walk(sourceDirectory)) {
            sourceFiles = paths
                    .filter(path -> path.toString()
                            .endsWith(".java"))
                    .sorted()
                    .toList();
        }

        JavaCompiler compiler =
                ToolProvider.getSystemJavaCompiler();

        if (compiler == null) {
            throw new IllegalStateException(
                    "Integration test requires a full JDK, not a JRE"
            );
        }

        try (StandardJavaFileManager fileManager =
                     compiler.getStandardFileManager(
                             null,
                             null,
                             null
                     )) {

            var compilationUnits =
                    fileManager.getJavaFileObjectsFromPaths(
                            sourceFiles
                    );

            List<String> options = List.of(
                    "--release",
                    "17",
                    "-classpath",
                    System.getProperty("java.class.path"),
                    "-d",
                    classesDirectory.toString()
            );

            boolean compiled = compiler.getTask(
                    null,
                    fileManager,
                    null,
                    options,
                    null,
                    compilationUnits
            ).call();

            if (!compiled) {
                throw new IllegalStateException(
                        "Failed to compile plugin module: "
                                + moduleName
                );
            }
        }

        copyDirectory(
                resourcesDirectory,
                classesDirectory
        );
        createJar(classesDirectory, targetJar);
    }

    private void copyDirectory(
            Path sourceDirectory,
            Path targetDirectory
    ) throws IOException {
        if (!Files.isDirectory(sourceDirectory)) {
            return;
        }

        try (var paths = Files.walk(sourceDirectory)) {
            for (Path source : paths.toList()) {
                Path relative = sourceDirectory.relativize(source);
                Path target = targetDirectory.resolve(relative);

                if (Files.isDirectory(source)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(source, target);
                }
            }
        }
    }

    private void createJar(
            Path classesDirectory,
            Path targetJar
    ) throws IOException {
        Files.createDirectories(targetJar.getParent());

        try (JarOutputStream jar = new JarOutputStream(
                Files.newOutputStream(targetJar)
        )) {
            List<Path> files;

            try (var paths = Files.walk(classesDirectory)) {
                files = paths
                        .filter(Files::isRegularFile)
                        .sorted()
                        .toList();
            }

            for (Path file : files) {
                String entryName = classesDirectory
                        .relativize(file)
                        .toString()
                        .replace('\\', '/');

                jar.putNextEntry(new JarEntry(entryName));
                Files.copy(file, jar);
                jar.closeEntry();
            }
        }
    }

    private Path findProjectRoot() {
        Path current = Path.of("")
                .toAbsolutePath()
                .normalize();

        while (current != null) {
            if (Files.isRegularFile(current.resolve("pom.xml"))
                    && Files.isDirectory(
                    current.resolve("plugins")
            )) {
                return current;
            }

            current = current.getParent();
        }

        throw new IllegalStateException(
                "Cannot locate modular-search-engine project root"
        );
    }
}
