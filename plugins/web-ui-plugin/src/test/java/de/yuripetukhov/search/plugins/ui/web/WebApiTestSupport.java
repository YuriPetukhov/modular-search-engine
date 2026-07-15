package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.context.ContextSearchComparisonResponse;
import de.yuripetukhov.search.api.context.ContextSearchResponse;
import de.yuripetukhov.search.api.exact.ExactSearchComparisonResponse;
import de.yuripetukhov.search.api.exact.ExactSearchResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchComparisonResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchResponse;
import de.yuripetukhov.search.api.similarity.SimilaritySearchComparisonResponse;
import de.yuripetukhov.search.api.similarity.SimilaritySearchResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsComparisonResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import de.yuripetukhov.search.api.vector.VectorSearchComparisonResponse;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;
import de.yuripetukhov.search.core.service.BasicSearchServiceFactory;
import de.yuripetukhov.search.plugin.management.api.PluginCatalog;
import de.yuripetukhov.search.plugins.index.sorted.SortedInvertedIndexAlgorithm;
import de.yuripetukhov.search.plugins.indexing.parallel.ParallelSegmentBatchIndexingAlgorithm;
import de.yuripetukhov.search.plugins.ranking.bm25.Bm25RankingAlgorithm;
import de.yuripetukhov.search.plugins.ranking.index.InMemoryTermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.plugins.topk.heap.BoundedPriorityQueueTopKAlgorithm;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.MapRuntimeSettings;
import de.yuripetukhov.search.runtime.RuntimeSettings;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;
import de.yuripetukhov.search.spi.vector.VectorSearchService;
import de.yuripetukhov.search.spi.source.SourceSyncService;
import de.yuripetukhov.search.spi.storage.SearchStateStore;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class WebApiTestSupport {

    private static final String TOKEN_SEPARATOR = "[^\\p{L}\\p{N}]+";

    private WebApiTestSupport() {
    }

    static ServiceFixture service(
            Path snapshotPath,
            boolean loadOnStart
    ) {
        return service(
                snapshotPath,
                loadOnStart,
                new SimpleTextAnalysisService()
        );
    }

    static ServiceFixture service(
            Path snapshotPath,
            boolean loadOnStart,
            TextAnalysisService analysisService
    ) {
        ParallelSegmentBatchIndexingAlgorithm batchIndexing =
                new ParallelSegmentBatchIndexingAlgorithm(4);

        SearchService searchService = new BasicSearchServiceFactory().create(
                analysisService,
                batchIndexing,
                new SortedInvertedIndexAlgorithm(),
                new InMemoryTermStatisticsIndexAlgorithm(),
                new Bm25RankingAlgorithm(),
                new BoundedPriorityQueueTopKAlgorithm(),
                new TestFileSearchStateStore(snapshotPath),
                loadOnStart,
                false
        );

        return new ServiceFixture(searchService, batchIndexing);
    }

    static WebServer server(SearchService searchService) {
        return server(searchService, emptySourceSyncService());
    }

    static WebServer server(
            SearchService searchService,
            Path projectRoot,
            boolean developmentTasksEnabled
    ) {
        return server(
                searchService,
                emptySourceSyncService(),
                projectRoot,
                developmentTasksEnabled
        );
    }

    static WebServer server(
            SearchService searchService,
            SourceSyncService sourceSyncService
    ) {
        return server(
                searchService,
                sourceSyncService,
                Path.of("."),
                false
        );
    }

    static WebServer server(
            SearchService searchService,
            SourceSyncService sourceSyncService,
            Path projectRoot,
            boolean developmentTasksEnabled
    ) {
        RuntimeSettings settings = new MapRuntimeSettings(Map.of(
                "web.host", "127.0.0.1",
                "web.port", "0",
                "web.open-browser", "false",
                "web.project-root", projectRoot.toString(),
                "web.upload.max-bytes", "1048576",
                "web.development-tasks.enabled",
                Boolean.toString(developmentTasksEnabled)
        ));

        ComponentBindings bindings = new TestComponentBindings(Map.of(
                "search.service.id", "basic-search",
                "index.algorithm.id", "sorted-inverted-index",
                "ranking.algorithm.id", "bm25",
                "topk.algorithm.id", "bounded-priority-queue"
        ));

        PluginCatalog pluginCatalog = () -> List.of();

        return new WebServer(
                searchService,
                emptyExactSearchService(),
                emptyMultiPatternSearchService(),
                emptyContextSearchService(),
                emptySimilaritySearchService(),
                emptyCorpusStatisticsService(),
                emptyVectorSearchService(),
                sourceSyncService,
                pluginCatalog,
                bindings,
                settings,
                WebConfiguration.from(settings),
                () -> {

                }
        );
    }



    private static ExactSearchService emptyExactSearchService() {
        return new ExactSearchService() {
            @Override
            public List<String> algorithmIds() {
                return List.of("test-exact-search");
            }

            @Override
            public String defaultAlgorithmId() {
                return "test-exact-search";
            }

            @Override
            public ExactSearchResponse search(
                    String query,
                    String algorithmId,
                    boolean caseSensitive,
                    int limit
            ) {
                return new ExactSearchResponse(
                        query,
                        algorithmId == null || algorithmId.isBlank()
                                ? defaultAlgorithmId()
                                : algorithmId,
                        caseSensitive,
                        limit,
                        0,
                        0,
                        0L,
                        List.of()
                );
            }

            @Override
            public ExactSearchComparisonResponse compare(
                    String query,
                    boolean caseSensitive,
                    int limit
            ) {
                return new ExactSearchComparisonResponse(
                        query,
                        caseSensitive,
                        limit,
                        List.of(search(
                                query,
                                defaultAlgorithmId(),
                                caseSensitive,
                                limit
                        ))
                );
            }
        };
    }

    private static ContextSearchService emptyContextSearchService() {
        return new ContextSearchService() {
            @Override
            public List<String> algorithmIds() {
                return List.of("test-context-search");
            }

            @Override
            public String defaultAlgorithmId() {
                return "test-context-search";
            }

            @Override
            public ContextSearchResponse search(
                    String query,
                    String algorithmId,
                    boolean caseSensitive,
                    int contextWords,
                    int limit
            ) {
                return new ContextSearchResponse(
                        query,
                        algorithmId == null || algorithmId.isBlank()
                                ? defaultAlgorithmId()
                                : algorithmId,
                        caseSensitive,
                        contextWords,
                        limit,
                        0,
                        0,
                        0,
                        0L,
                        List.of()
                );
            }

            @Override
            public ContextSearchComparisonResponse compare(
                    String query,
                    boolean caseSensitive,
                    int contextWords,
                    int limit
            ) {
                return new ContextSearchComparisonResponse(
                        query,
                        caseSensitive,
                        contextWords,
                        limit,
                        List.of(search(
                                query,
                                defaultAlgorithmId(),
                                caseSensitive,
                                contextWords,
                                limit
                        ))
                );
            }
        };
    }

    private static MultiPatternSearchService emptyMultiPatternSearchService() {
        return new MultiPatternSearchService() {
            @Override
            public List<String> algorithmIds() {
                return List.of("test-multi-pattern-search");
            }

            @Override
            public String defaultAlgorithmId() {
                return "test-multi-pattern-search";
            }

            @Override
            public MultiPatternSearchResponse search(
                    List<String> patterns,
                    String algorithmId,
                    boolean caseSensitive,
                    int limit
            ) {
                return new MultiPatternSearchResponse(
                        patterns,
                        algorithmId == null || algorithmId.isBlank()
                                ? defaultAlgorithmId()
                                : algorithmId,
                        caseSensitive,
                        limit,
                        0,
                        0,
                        0,
                        0L,
                        List.of()
                );
            }

            @Override
            public MultiPatternSearchComparisonResponse compare(
                    List<String> patterns,
                    boolean caseSensitive,
                    int limit
            ) {
                return new MultiPatternSearchComparisonResponse(
                        patterns,
                        caseSensitive,
                        limit,
                        List.of(search(
                                patterns,
                                defaultAlgorithmId(),
                                caseSensitive,
                                limit
                        ))
                );
            }
        };
    }

    private static SimilaritySearchService emptySimilaritySearchService() {
        return new SimilaritySearchService() {
            @Override
            public List<String> algorithmIds() {
                return List.of("test-similarity-search");
            }

            @Override
            public String defaultAlgorithmId() {
                return "test-similarity-search";
            }

            @Override
            public SimilaritySearchResponse search(
                    String algorithmId,
                    double minScore,
                    int limit
            ) {
                return new SimilaritySearchResponse(
                        algorithmId == null || algorithmId.isBlank()
                                ? defaultAlgorithmId()
                                : algorithmId,
                        minScore,
                        limit,
                        0,
                        0,
                        0,
                        0L,
                        List.of()
                );
            }

            @Override
            public SimilaritySearchComparisonResponse compare(
                    double minScore,
                    int limit
            ) {
                return new SimilaritySearchComparisonResponse(
                        minScore,
                        limit,
                        List.of(search(
                                defaultAlgorithmId(),
                                minScore,
                                limit
                        ))
                );
            }
        };
    }

    private static CorpusStatisticsService emptyCorpusStatisticsService() {
        return new CorpusStatisticsService() {
            @Override
            public List<String> algorithmIds() {
                return List.of("test-corpus-statistics");
            }

            @Override
            public String defaultAlgorithmId() {
                return "test-corpus-statistics";
            }

            @Override
            public CorpusStatisticsResponse analyze(
                    String algorithmId,
                    int topTermLimit
            ) {
                return new CorpusStatisticsResponse(
                        algorithmId == null || algorithmId.isBlank()
                                ? defaultAlgorithmId()
                                : algorithmId,
                        0,
                        0L,
                        0L,
                        topTermLimit,
                        0L,
                        0L,
                        "test corpus statistics",
                        List.of()
                );
            }

            @Override
            public CorpusStatisticsComparisonResponse compare(
                    int topTermLimit
            ) {
                return new CorpusStatisticsComparisonResponse(
                        topTermLimit,
                        List.of(analyze(defaultAlgorithmId(), topTermLimit))
                );
            }
        };
    }

    private static VectorSearchService emptyVectorSearchService() {
        return new VectorSearchService() {
            @Override
            public List<String> algorithmIds() {
                return List.of("test-vector-search");
            }

            @Override
            public String defaultAlgorithmId() {
                return "test-vector-search";
            }

            @Override
            public VectorSearchResponse search(
                    String query,
                    String algorithmId,
                    int limit
            ) {
                return new VectorSearchResponse(
                        query,
                        algorithmId == null || algorithmId.isBlank()
                                ? defaultAlgorithmId()
                                : algorithmId,
                        limit,
                        0,
                        0L,
                        "test vector search",
                        List.of()
                );
            }

            @Override
            public VectorSearchComparisonResponse compare(
                    String query,
                    int limit
            ) {
                return new VectorSearchComparisonResponse(
                        query,
                        limit,
                        List.of(search(
                                query,
                                defaultAlgorithmId(),
                                limit
                        ))
                );
            }
        };
    }

    private static SourceSyncService emptySourceSyncService() {
        return new SourceSyncService() {
            @Override
            public List<SourceDescriptor> sources() {
                return List.of();
            }

            @Override
            public SourceSyncReport sync(
                    String sourceId,
                    int parallelism
            ) {
                throw new IllegalArgumentException(
                        "Unknown document source: " + sourceId
                );
            }

            @Override
            public SourceSyncReport sync(
                    SourceDescriptor descriptor,
                    int parallelism
            ) {
                throw new IllegalArgumentException(
                        "Unknown document source: "
                                + descriptor.sourceId()
                );
            }

            @Override
            public Optional<SourceSyncReport> lastReport(
                    String sourceId
            ) {
                return Optional.empty();
            }
        };
    }

    static final class ServiceFixture implements AutoCloseable {

        private final SearchService searchService;
        private final ParallelSegmentBatchIndexingAlgorithm batchIndexing;

        private ServiceFixture(
                SearchService searchService,
                ParallelSegmentBatchIndexingAlgorithm batchIndexing
        ) {
            this.searchService = searchService;
            this.batchIndexing = batchIndexing;
        }

        SearchService searchService() {
            return searchService;
        }

        @Override
        public void close() {
            batchIndexing.close();
        }
    }

    static class SimpleTextAnalysisService implements TextAnalysisService {

        @Override
        public TextAnalysisResult analyze(String text) {
            List<String> tokens = text.isBlank()
                    ? List.of()
                    : Arrays.stream(
                                    text.toLowerCase(Locale.ROOT)
                                            .split(TOKEN_SEPARATOR)
                            )
                            .filter(token -> !token.isBlank())
                            .toList();

            return new TextAnalysisResult(text, tokens);
        }
    }

    static final class BlockingTextAnalysisService
            extends SimpleTextAnalysisService {

        private final String marker;
        private final CountDownLatch started = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);

        BlockingTextAnalysisService(String marker) {
            this.marker = marker;
        }

        @Override
        public TextAnalysisResult analyze(String text) {
            if (text.contains(marker)) {
                started.countDown();

                try {
                    if (!release.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "Timed out waiting to release test indexing"
                        );
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(
                            "Interrupted while waiting in test analysis",
                            exception
                    );
                }
            }

            return super.analyze(text);
        }

        boolean awaitStarted(long timeout, TimeUnit unit)
                throws InterruptedException {
            return started.await(timeout, unit);
        }

        void release() {
            release.countDown();
        }
    }

    private record TestComponentBindings(Map<String, String> values)
            implements ComponentBindings {

        private TestComponentBindings {
            values = Map.copyOf(new LinkedHashMap<>(values));
        }

        @Override
        public String requiredId(String bindingKey) {
            String value = values.get(bindingKey);
            if (value == null) {
                throw new IllegalStateException(
                        "Missing test binding: " + bindingKey
                );
            }
            return value;
        }

        @Override
        public Map<String, String> snapshot() {
            return values;
        }
    }

    private static final class TestFileSearchStateStore
            implements SearchStateStore {

        private final Path path;

        private TestFileSearchStateStore(Path path) {
            this.path = path.toAbsolutePath().normalize();
        }

        @Override
        public SearchStateSnapshot load() {
            if (!Files.exists(path)) {
                return SearchStateSnapshot.empty();
            }

            try (DataInputStream input = new DataInputStream(
                    Files.newInputStream(path)
            )) {
                int documentCount = input.readInt();
                var documents = new java.util.ArrayList<StoredDocumentSnapshot>(
                        documentCount
                );

                for (int index = 0; index < documentCount; index++) {
                    String documentId = input.readUTF();
                    String text = input.readUTF();
                    String title = input.readUTF();
                    String uri = input.readUTF();
                    int termCount = input.readInt();
                    var terms = new java.util.ArrayList<String>(termCount);

                    for (int termIndex = 0;
                         termIndex < termCount;
                         termIndex++) {
                        terms.add(input.readUTF());
                    }

                    documents.add(new StoredDocumentSnapshot(
                            documentId,
                            text,
                            title,
                            uri,
                            terms
                    ));
                }

                return new SearchStateSnapshot(documents);
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "Failed to load test snapshot: " + path,
                        exception
                );
            }
        }

        @Override
        public void save(SearchStateSnapshot snapshot) {
            try {
                Path parent = path.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }

                try (DataOutputStream output = new DataOutputStream(
                        Files.newOutputStream(path)
                )) {
                    output.writeInt(snapshot.documentCount());

                    for (StoredDocumentSnapshot document :
                            snapshot.documents()) {
                        output.writeUTF(document.documentId());
                        output.writeUTF(document.text());
                        output.writeUTF(document.title());
                        output.writeUTF(document.uri());
                        output.writeInt(document.terms().size());

                        for (String term : document.terms()) {
                            output.writeUTF(term);
                        }
                    }
                }
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "Failed to save test snapshot: " + path,
                        exception
                );
            }
        }

        @Override
        public String location() {
            return path.toString();
        }
    }
}
