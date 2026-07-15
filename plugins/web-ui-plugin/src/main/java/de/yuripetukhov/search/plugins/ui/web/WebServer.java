package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugins.ui.web.task.DemoTaskManager;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;
import de.yuripetukhov.search.spi.vector.VectorSearchService;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.source.SourceSyncService;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;

import java.net.URI;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;








final class WebServer implements AutoCloseable {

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
    private final Runnable shutdown;
    private final AtomicBoolean started = new AtomicBoolean();
    private final AtomicBoolean closed = new AtomicBoolean();

    private volatile Javalin application;
    private volatile DemoTaskManager taskManager;

    WebServer(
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
            WebConfiguration configuration,
            Runnable shutdown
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
        this.shutdown = Objects.requireNonNull(shutdown);
    }

    void start() {
        if (closed.get()) {
            throw new IllegalStateException("Web server is already closed");
        }

        if (!started.compareAndSet(false, true)) {
            throw new IllegalStateException("Web server is already started");
        }

        DemoTaskManager newTaskManager = new DemoTaskManager(
                configuration.developmentTasksEnabled(),
                configuration.projectRoot()
        );
        taskManager = newTaskManager;

        WebApi api = new WebApi(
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
                newTaskManager,
                () -> baseUri().toString(),
                shutdown
        );

        Javalin newApplication = createApplication(api);
        application = newApplication;

        try {
            newApplication.start();
        } catch (RuntimeException exception) {
            close();
            throw exception;
        }
    }

    URI baseUri() {
        Javalin current = application;

        if (current == null || !started.get() || closed.get()) {
            throw new IllegalStateException("Web server is not running");
        }

        return URI.create(configuration.baseUrl(current.port()));
    }

    private Javalin createApplication(WebApi api) {
        return Javalin.create(config -> {
            config.startup.showJavalinBanner = false;
            config.jetty.host = configuration.host();
            config.jetty.port = configuration.port();
            config.http.maxRequestSize = configuration.uploadMaxBytes();
            config.staticFiles.add("/web", Location.CLASSPATH);

            config.routes.get(
                    "/",
                    context -> context.redirect("/index.html")
            );
            config.routes.get("/api/status", api::status);
            config.routes.get("/api/plugins", api::plugins);
            config.routes.get("/api/sources", api::sources);
            config.routes.post(
                    "/api/sources/{sourceId}/sync",
                    api::syncSource
            );
            config.routes.get("/api/documents", api::documents);
            config.routes.post("/api/documents", api::indexDocument);
            config.routes.post(
                    "/api/documents/import",
                    api::importDocuments
            );
            config.routes.post(
                    "/api/search/boolean",
                    api::booleanSearch
            );
            config.routes.post(
                    "/api/search/ranked",
                    api::rankedSearch
            );
            config.routes.post(
                    "/api/search/exact",
                    api::exactSearch
            );
            config.routes.post(
                    "/api/search/exact/compare",
                    api::exactSearchCompare
            );
            config.routes.post(
                    "/api/search/patterns",
                    api::multiPatternSearch
            );
            config.routes.post(
                    "/api/search/patterns/compare",
                    api::multiPatternSearchCompare
            );
            config.routes.post(
                    "/api/search/context",
                    api::contextSearch
            );
            config.routes.post(
                    "/api/search/context/compare",
                    api::contextSearchCompare
            );
            config.routes.post(
                    "/api/search/similar",
                    api::similaritySearch
            );
            config.routes.post(
                    "/api/search/similar/compare",
                    api::similaritySearchCompare
            );
            config.routes.post(
                    "/api/statistics/corpus",
                    api::corpusStatistics
            );
            config.routes.post(
                    "/api/statistics/corpus/compare",
                    api::corpusStatisticsCompare
            );
            config.routes.post(
                    "/api/search/vector",
                    api::vectorSearch
            );
            config.routes.post(
                    "/api/search/vector/compare",
                    api::vectorSearchCompare
            );
            config.routes.post("/api/storage/save", api::save);
            config.routes.get("/api/benchmarks", api::benchmarks);
            config.routes.get(
                    "/api/tasks/definitions",
                    api::taskDefinitions
            );
            config.routes.get("/api/tasks", api::taskRuns);
            config.routes.get("/api/tasks/{runId}", api::taskRun);
            config.routes.post(
                    "/api/tasks/run/{taskId}",
                    api::startTask
            );
            config.routes.post(
                    "/api/tasks/{runId}/cancel",
                    api::cancelTask
            );
            config.routes.post(
                    "/api/system/shutdown",
                    api::shutdown
            );
        });
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        RuntimeException failure = null;

        Javalin currentApplication = application;
        if (currentApplication != null) {
            try {
                currentApplication.stop();
            } catch (RuntimeException exception) {
                failure = exception;
            }
        }

        DemoTaskManager currentTaskManager = taskManager;
        if (currentTaskManager != null) {
            try {
                currentTaskManager.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }

        if (failure != null) {
            throw failure;
        }
    }
}
