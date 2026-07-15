package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.application.ApplicationEntrypoint;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;
import de.yuripetukhov.search.spi.vector.VectorSearchService;
import de.yuripetukhov.search.spi.source.SourceSyncService;

import java.awt.Desktop;
import java.net.URI;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

final class WebApplication implements ApplicationEntrypoint {

    private final SearchService searchService;
    private final ExactSearchService exactSearchService;
    private final MultiPatternSearchService multiPatternSearchService;
    private final ContextSearchService contextSearchService;
    private final SimilaritySearchService similaritySearchService;
    private final CorpusStatisticsService corpusStatisticsService;
    private final VectorSearchService vectorSearchService;
    private final SourceSyncService sourceSyncService;
    private final PluginCatalog pluginCatalog;
    private final ComponentBindings bindings;
    private final RuntimeSettings settings;
    private final WebConfiguration configuration;
    private final CountDownLatch stopped = new CountDownLatch(1);
    private final AtomicBoolean stopRequested = new AtomicBoolean();

    private volatile WebServer server;

    WebApplication(
            SearchService searchService,
            ExactSearchService exactSearchService,
            MultiPatternSearchService multiPatternSearchService,
            ContextSearchService contextSearchService,
            SimilaritySearchService similaritySearchService,
            CorpusStatisticsService corpusStatisticsService,
            VectorSearchService vectorSearchService,
            SourceSyncService sourceSyncService,
            PluginCatalog pluginCatalog,
            ComponentBindings bindings,
            RuntimeSettings settings,
            WebConfiguration configuration
    ) {
        this.searchService = Objects.requireNonNull(searchService);
        this.exactSearchService = Objects.requireNonNull(exactSearchService);
        this.multiPatternSearchService = Objects.requireNonNull(
                multiPatternSearchService
        );
        this.contextSearchService = Objects.requireNonNull(
                contextSearchService
        );
        this.similaritySearchService = Objects.requireNonNull(
                similaritySearchService
        );
        this.corpusStatisticsService = Objects.requireNonNull(
                corpusStatisticsService
        );
        this.vectorSearchService = Objects.requireNonNull(
                vectorSearchService
        );
        this.sourceSyncService = Objects.requireNonNull(sourceSyncService);
        this.pluginCatalog = Objects.requireNonNull(pluginCatalog);
        this.bindings = Objects.requireNonNull(bindings);
        this.settings = Objects.requireNonNull(settings);
        this.configuration = Objects.requireNonNull(configuration);
    }

    @Override
    public void run() {
        WebServer currentServer = new WebServer(
                searchService,
                exactSearchService,
                multiPatternSearchService,
                contextSearchService,
                similaritySearchService,
                corpusStatisticsService,
                vectorSearchService,
                sourceSyncService,
                pluginCatalog,
                bindings,
                settings,
                configuration,
                this::stop
        );
        server = currentServer;

        Thread shutdownHook = new Thread(
                this::stop,
                "web-ui-jvm-shutdown"
        );
        Runtime.getRuntime().addShutdownHook(shutdownHook);

        try {
            currentServer.start();
            URI baseUri = currentServer.baseUri();

            System.out.println("Web UI started: " + baseUri);
            System.out.println(
                    "Use the web Stop server action or press Ctrl+C to exit."
            );

            openBrowser(baseUri);
            stopped.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            stop();
        } finally {
            try {
                Runtime.getRuntime().removeShutdownHook(shutdownHook);
            } catch (IllegalStateException ignored) {

            }

            closeServer(currentServer);
        }
    }

    private void openBrowser(URI baseUri) {
        if (!configuration.openBrowser()
                || !Desktop.isDesktopSupported()) {
            return;
        }

        try {
            Desktop.getDesktop().browse(baseUri);
        } catch (Exception exception) {
            System.out.println(
                    "Could not open the browser automatically: "
                            + exception.getMessage()
            );
        }
    }

    private void stop() {
        if (!stopRequested.compareAndSet(false, true)) {
            return;
        }

        closeServer(server);
        stopped.countDown();
    }

    private void closeServer(WebServer currentServer) {
        if (currentServer == null) {
            return;
        }

        try {
            currentServer.close();
        } catch (RuntimeException exception) {
            System.err.println(
                    "Failed to stop Web UI cleanly: "
                            + exception.getMessage()
            );
        }
    }
}
