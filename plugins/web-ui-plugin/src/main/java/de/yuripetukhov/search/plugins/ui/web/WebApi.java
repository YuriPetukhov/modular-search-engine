package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceSyncReport;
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
import de.yuripetukhov.search.spi.source.SourceSyncException;
import de.yuripetukhov.search.spi.source.SourceSyncService;
import io.javalin.http.Context;
import io.javalin.http.UploadedFile;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

final class WebApi {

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
    private final DemoTaskManager taskManager;
    private final TsvUploadParser tsvParser = new TsvUploadParser();
    private final Supplier<String> baseUrl;
    private final Runnable shutdown;

    WebApi(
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
            DemoTaskManager taskManager,
            Supplier<String> baseUrl,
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
        this.taskManager = Objects.requireNonNull(taskManager);
        this.baseUrl = Objects.requireNonNull(baseUrl);
        this.shutdown = Objects.requireNonNull(shutdown);
    }

    void status(Context context) {
        ok(context, WebApiJson.status(
                searchService.documents().size(),
                pluginCatalog.plugins().size(),
                bindings.snapshot(),
                settings.snapshot(),
                taskManager.enabled(),
                baseUrl.get()
        ));
    }

    void plugins(Context context) {
        ok(context, WebApiJson.plugins(pluginCatalog.plugins()));
    }


    void sources(Context context) {
        execute(context, () -> {
            List<SourceDescriptor> sources = sourceSyncService.sources();
            Map<String, SourceSyncReport> reports = new LinkedHashMap<>();

            for (SourceDescriptor source : sources) {
                sourceSyncService.lastReport(source.sourceId())
                        .ifPresent(report -> reports.put(
                                source.sourceId(),
                                report
                        ));
            }

            return WebApiJson.sources(sources, reports);
        });
    }

    void syncSource(Context context) {
        try {
            String sourceId = context.pathParam("sourceId");
            int parallelism = boundedInteger(
                    context.formParam("parallelism"),
                    Math.max(
                            1,
                            Runtime.getRuntime().availableProcessors()
                    ),
                    1,
                    256,
                    "parallelism"
            );

            ok(context, WebApiJson.sourceSyncReport(
                    sourceSyncService.sync(sourceId, parallelism)
            ));
        } catch (SourceSyncException exception) {
            context.status(409);
            ok(context, WebApiJson.sourceSyncFailure(
                    exception.getMessage(),
                    exception.report()
            ));
        } catch (IllegalArgumentException exception) {
            error(context, 400, exception.getMessage());
        } catch (IllegalStateException exception) {
            error(context, 409, exception.getMessage());
        } catch (RuntimeException exception) {
            error(
                    context,
                    500,
                    "Operation failed: " + exception.getMessage()
            );
        }
    }

    void documents(Context context) {
        execute(context, () -> {
            List<Document> all = searchService.documents();
            int offset = boundedInteger(
                    context.queryParam("offset"),
                    0,
                    0,
                    Integer.MAX_VALUE,
                    "offset"
            );
            int limit = boundedInteger(
                    context.queryParam("limit"),
                    100,
                    1,
                    1000,
                    "limit"
            );
            int from = Math.min(offset, all.size());
            int to = Math.min(from + limit, all.size());
            return WebApiJson.documents(
                    all.size(),
                    from,
                    limit,
                    all.subList(from, to)
            );
        });
    }

    void indexDocument(Context context) {
        execute(context, () -> {
            Document document = new Document(
                    requiredForm(context, "documentId"),
                    requiredForm(context, "text")
            );
            searchService.index(document);
            return WebApiJson.indexed(document);
        });
    }

    void importDocuments(Context context) {
        execute(context, () -> {
            UploadedFile upload = context.uploadedFile("file");
            if (upload == null) {
                throw new IllegalArgumentException(
                        "TSV file is required"
                );
            }

            int parallelism = boundedInteger(
                    context.formParam("parallelism"),
                    Math.max(1, Runtime.getRuntime().availableProcessors()),
                    1,
                    256,
                    "parallelism"
            );

            String content;
            try {
                content = LimitedInputReader.readUtf8(
                        upload.content(),
                        configuration.uploadMaxBytes()
                );
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "Failed to read uploaded TSV",
                        exception
                );
            }

            List<Document> documents = tsvParser.parse(content);
            BatchIndexingReport report = searchService.indexBatch(
                    documents,
                    parallelism
            );
            return WebApiJson.batch(report, upload.filename());
        });
    }

    void booleanSearch(Context context) {
        execute(context, () -> WebApiJson.booleanSearch(
                searchService.search(
                        requiredForm(context, "query"),
                        SearchMode.parse(requiredForm(context, "mode"))
                )
        ));
    }

    void rankedSearch(Context context) {
        execute(context, () -> WebApiJson.rankedSearch(
                searchService.searchTopK(
                        requiredForm(context, "query"),
                        boundedInteger(
                                context.formParam("limit"),
                                10,
                                1,
                                1000,
                                "limit"
                        )
                )
        ));
    }

    void exactSearch(Context context) {
        execute(context, () -> WebApiJson.exactSearch(
                exactSearchService.search(
                        requiredForm(context, "query"),
                        context.formParam("algorithmId"),
                        booleanForm(context, "caseSensitive", false),
                        boundedInteger(
                                context.formParam("limit"),
                                20,
                                1,
                                1000,
                                "limit"
                        )
                )
        ));
    }

    void exactSearchCompare(Context context) {
        execute(context, () -> WebApiJson.exactSearchComparison(
                exactSearchService.compare(
                        requiredForm(context, "query"),
                        booleanForm(context, "caseSensitive", false),
                        boundedInteger(
                                context.formParam("limit"),
                                20,
                                1,
                                1000,
                                "limit"
                        )
                )
        ));
    }

    void multiPatternSearch(Context context) {
        execute(context, () -> WebApiJson.multiPatternSearch(
                multiPatternSearchService.search(
                        patterns(context),
                        context.formParam("algorithmId"),
                        booleanForm(context, "caseSensitive", false),
                        boundedInteger(
                                context.formParam("limit"),
                                50,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void multiPatternSearchCompare(Context context) {
        execute(context, () -> WebApiJson.multiPatternSearchComparison(
                multiPatternSearchService.compare(
                        patterns(context),
                        booleanForm(context, "caseSensitive", false),
                        boundedInteger(
                                context.formParam("limit"),
                                50,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void contextSearch(Context context) {
        execute(context, () -> WebApiJson.contextSearch(
                contextSearchService.search(
                        requiredForm(context, "query"),
                        context.formParam("algorithmId"),
                        booleanForm(context, "caseSensitive", false),
                        boundedInteger(
                                context.formParam("contextWords"),
                                6,
                                1,
                                50,
                                "contextWords"
                        ),
                        boundedInteger(
                                context.formParam("limit"),
                                50,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void contextSearchCompare(Context context) {
        execute(context, () -> WebApiJson.contextSearchComparison(
                contextSearchService.compare(
                        requiredForm(context, "query"),
                        booleanForm(context, "caseSensitive", false),
                        boundedInteger(
                                context.formParam("contextWords"),
                                6,
                                1,
                                50,
                                "contextWords"
                        ),
                        boundedInteger(
                                context.formParam("limit"),
                                50,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void similaritySearch(Context context) {
        execute(context, () -> WebApiJson.similaritySearch(
                similaritySearchService.search(
                        context.formParam("algorithmId"),
                        boundedDouble(
                                context.formParam("minScore"),
                                0.80,
                                0.0,
                                1.0,
                                "minScore"
                        ),
                        boundedInteger(
                                context.formParam("limit"),
                                50,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void similaritySearchCompare(Context context) {
        execute(context, () -> WebApiJson.similaritySearchComparison(
                similaritySearchService.compare(
                        boundedDouble(
                                context.formParam("minScore"),
                                0.80,
                                0.0,
                                1.0,
                                "minScore"
                        ),
                        boundedInteger(
                                context.formParam("limit"),
                                50,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void corpusStatistics(Context context) {
        execute(context, () -> WebApiJson.corpusStatistics(
                corpusStatisticsService.analyze(
                        context.formParam("algorithmId"),
                        boundedInteger(
                                context.formParam("topTerms"),
                                20,
                                1,
                                500,
                                "topTerms"
                        )
                )
        ));
    }

    void corpusStatisticsCompare(Context context) {
        execute(context, () -> WebApiJson.corpusStatisticsComparison(
                corpusStatisticsService.compare(
                        boundedInteger(
                                context.formParam("topTerms"),
                                20,
                                1,
                                500,
                                "topTerms"
                        )
                )
        ));
    }

    void vectorSearch(Context context) {
        execute(context, () -> WebApiJson.vectorSearch(
                vectorSearchService.search(
                        requiredForm(context, "query"),
                        context.formParam("algorithmId"),
                        boundedInteger(
                                context.formParam("limit"),
                                20,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void vectorSearchCompare(Context context) {
        execute(context, () -> WebApiJson.vectorSearchComparison(
                vectorSearchService.compare(
                        requiredForm(context, "query"),
                        boundedInteger(
                                context.formParam("limit"),
                                20,
                                1,
                                5000,
                                "limit"
                        )
                )
        ));
    }

    void save(Context context) {
        execute(context, () -> WebApiJson.storage(
                searchService.save()
        ));
    }

    void benchmarks(Context context) {
        execute(context, () -> WebApiJson.benchmarkSnapshots(
                taskManager.benchmarkSnapshots()
        ));
    }

    void taskDefinitions(Context context) {
        execute(context, () -> WebApiJson.taskDefinitions(
                taskManager.definitions()
        ));
    }

    void taskRuns(Context context) {
        execute(context, () -> WebApiJson.taskSnapshots(
                taskManager.snapshots()
        ));
    }

    void taskRun(Context context) {
        execute(context, () -> WebApiJson.taskSnapshot(
                taskManager.snapshot(context.pathParam("runId"))
        ));
    }

    void startTask(Context context) {
        execute(context, () -> WebApiJson.taskSnapshot(
                taskManager.submit(context.pathParam("taskId"))
        ));
    }

    void cancelTask(Context context) {
        execute(context, () -> WebApiJson.taskSnapshot(
                taskManager.cancel(context.pathParam("runId"))
        ));
    }

    void shutdown(Context context) {
        ok(context, "{\"status\":\"stopping\"}");
        Thread thread = new Thread(() -> {
            try {
                Thread.sleep(150L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            shutdown.run();
        }, "web-ui-shutdown");
        thread.setDaemon(true);
        thread.start();
    }

    private void execute(Context context, JsonOperation operation) {
        try {
            ok(context, operation.execute());
        } catch (IllegalArgumentException exception) {
            error(context, 400, exception.getMessage());
        } catch (IllegalStateException exception) {
            error(context, 409, exception.getMessage());
        } catch (RuntimeException exception) {
            error(context, 500, "Operation failed: " + exception.getMessage());
        }
    }

    private void ok(Context context, String json) {
        context.contentType("application/json; charset=utf-8");
        context.result(json);
    }

    private void error(Context context, int status, String message) {
        context.status(status);
        ok(context, JsonText.error(
                message == null ? "Unexpected error" : message
        ));
    }

    private String requiredForm(Context context, String name) {
        String value = context.formParam(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Form field is required: " + name
            );
        }
        return value.trim();
    }

    private List<String> patterns(Context context) {
        String value = requiredForm(context, "patterns");
        List<String> patterns = value.lines()
                .flatMap(line -> List.of(line.split(",")).stream())
                .map(String::trim)
                .filter(pattern -> !pattern.isBlank())
                .distinct()
                .toList();

        if (patterns.isEmpty()) {
            throw new IllegalArgumentException(
                    "Form field must contain at least one pattern: patterns"
            );
        }

        return patterns;
    }

    private boolean booleanForm(
            Context context,
            String name,
            boolean defaultValue
    ) {
        String value = context.formParam(name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return "true".equalsIgnoreCase(value)
                || "on".equalsIgnoreCase(value)
                || "yes".equalsIgnoreCase(value)
                || "1".equals(value);
    }

    private int boundedInteger(
            String raw,
            int defaultValue,
            int minimum,
            int maximum,
            String name
    ) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < minimum || value > maximum) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    name + " must be from " + minimum + " to " + maximum,
                    exception
            );
        }
    }

    private double boundedDouble(
            String raw,
            double defaultValue,
            double minimum,
            double maximum,
            String name
    ) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            double value = Double.parseDouble(raw.trim());
            if (Double.isNaN(value) || Double.isInfinite(value)
                    || value < minimum || value > maximum) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    name + " must be from " + minimum + " to " + maximum,
                    exception
            );
        }
    }

    @FunctionalInterface
    private interface JsonOperation {
        String execute();
    }
}
