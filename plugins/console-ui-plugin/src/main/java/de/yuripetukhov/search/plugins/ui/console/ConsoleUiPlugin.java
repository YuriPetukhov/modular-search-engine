package de.yuripetukhov.search.plugins.ui.console;

import de.yuripetukhov.search.api.context.ContextSearchHit;
import de.yuripetukhov.search.api.context.ContextSearchResponse;
import de.yuripetukhov.search.api.exact.ExactSearchHit;
import de.yuripetukhov.search.api.exact.ExactSearchResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchHit;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchHit;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchHit;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.similarity.SimilarDocumentHit;
import de.yuripetukhov.search.api.similarity.SimilaritySearchResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import de.yuripetukhov.search.api.statistics.CorpusTermStat;
import de.yuripetukhov.search.api.vector.VectorSearchHit;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceScanError;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.api.storage.SearchStorageReport;
import de.yuripetukhov.search.runtime.ComponentBindings;
import de.yuripetukhov.search.runtime.RuntimeBindingKeys;
import de.yuripetukhov.search.runtime.RuntimeComponents;
import de.yuripetukhov.search.spi.application.ApplicationEntrypoint;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.plugin.Plugin;
import de.yuripetukhov.search.spi.plugin.PluginRegistrar;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;
import de.yuripetukhov.search.spi.vector.VectorSearchService;
import de.yuripetukhov.search.spi.source.SourceComponents;
import de.yuripetukhov.search.spi.source.SourceSyncException;
import de.yuripetukhov.search.spi.source.SourceSyncService;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConsoleUiPlugin implements Plugin {

    @Override
    public void register(PluginRegistrar registrar) {
        registrar.register(
                ApplicationEntrypoint.class,
                "console",
                resolver -> {
                    ComponentBindings bindings =
                            resolver.resolve(
                                    ComponentBindings.class,
                                    RuntimeComponents
                                            .COMPONENT_BINDINGS_ID
                            );

                    de.yuripetukhov.search.runtime.RuntimeSettings settings =
                            resolver.resolve(
                                    de.yuripetukhov.search.runtime.RuntimeSettings.class,
                                    RuntimeComponents.RUNTIME_SETTINGS_ID
                            );

                    return createApplication(
                            resolver.resolve(
                                    SearchService.class,
                                    bindings.requiredId(
                                            RuntimeBindingKeys
                                                    .SEARCH_SERVICE
                                    )
                            ),
                            resolver.resolve(
                                    ExactSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .EXACT_SEARCH_SERVICE,
                                            "basic-exact-search"
                                    )
                            ),
                            resolver.resolve(
                                    MultiPatternSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .MULTI_PATTERN_SEARCH_SERVICE,
                                            "basic-multi-pattern-search"
                                    )
                            ),
                            resolver.resolve(
                                    ContextSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .CONTEXT_SEARCH_SERVICE,
                                            "basic-context-search"
                                    )
                            ),
                            resolver.resolve(
                                    SimilaritySearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .SIMILARITY_SEARCH_SERVICE,
                                            "basic-similarity-search"
                                    )
                            ),
                            resolver.resolve(
                                    CorpusStatisticsService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .CORPUS_STATISTICS_SERVICE,
                                            "basic-corpus-statistics"
                                    )
                            ),
                            resolver.resolve(
                                    VectorSearchService.class,
                                    settings.optional(
                                            de.yuripetukhov.search.runtime
                                                    .RuntimeSettingKeys
                                                    .VECTOR_SEARCH_SERVICE,
                                            "basic-vector-search"
                                    )
                            ),
                            resolver.resolve(
                                    SourceSyncService.class,
                                    SourceComponents
                                            .SOURCE_SYNC_SERVICE_ID
                            )
                    );
                }
        );
    }

    private ApplicationEntrypoint createApplication(
            SearchService searchService,
            ExactSearchService exactSearchService,
            MultiPatternSearchService multiPatternSearchService,
            ContextSearchService contextSearchService,
            SimilaritySearchService similaritySearchService,
            CorpusStatisticsService corpusStatisticsService,
            VectorSearchService vectorSearchService,
            SourceSyncService sourceSyncService
    ) {
        PrintStream output = System.out;

        Map<String, ConsoleCommand> commands = Map.ofEntries(
                Map.entry(
                        "index",
                        arguments -> indexDocument(
                                arguments,
                                searchService,
                                output
                        )
                ),
                Map.entry(
                        "index-file",
                        arguments -> indexFile(
                                arguments,
                                sourceSyncService,
                                output
                        )
                ),
                Map.entry(
                        "sources",
                        ignored -> printSources(
                                sourceSyncService,
                                output
                        )
                ),
                Map.entry(
                        "source-sync",
                        arguments -> syncSource(
                                arguments,
                                sourceSyncService,
                                output
                        )
                ),
                Map.entry(
                        "source-status",
                        arguments -> printSourceStatus(
                                arguments,
                                sourceSyncService,
                                output
                        )
                ),
                Map.entry(
                        "search",
                        arguments -> search(
                                arguments,
                                searchService,
                                output
                        )
                ),
                Map.entry(
                        "rank",
                        arguments -> rank(
                                arguments,
                                searchService,
                                output
                        )
                ),
                Map.entry(
                        "exact",
                        arguments -> exact(
                                arguments,
                                exactSearchService,
                                output
                        )
                ),
                Map.entry(
                        "exact-compare",
                        arguments -> exactCompare(
                                arguments,
                                exactSearchService,
                                output
                        )
                ),
                Map.entry(
                        "pattern",
                        arguments -> pattern(
                                arguments,
                                multiPatternSearchService,
                                output
                        )
                ),
                Map.entry(
                        "pattern-compare",
                        arguments -> patternCompare(
                                arguments,
                                multiPatternSearchService,
                                output
                        )
                ),
                Map.entry(
                        "context",
                        arguments -> context(
                                arguments,
                                contextSearchService,
                                output
                        )
                ),
                Map.entry(
                        "context-compare",
                        arguments -> contextCompare(
                                arguments,
                                contextSearchService,
                                output
                        )
                ),
                Map.entry(
                        "similar",
                        arguments -> similar(
                                arguments,
                                similaritySearchService,
                                output
                        )
                ),
                Map.entry(
                        "similar-compare",
                        arguments -> similarCompare(
                                arguments,
                                similaritySearchService,
                                output
                        )
                ),
                Map.entry(
                        "stats",
                        arguments -> corpusStats(
                                arguments,
                                corpusStatisticsService,
                                output
                        )
                ),
                Map.entry(
                        "stats-compare",
                        arguments -> corpusStatsCompare(
                                arguments,
                                corpusStatisticsService,
                                output
                        )
                ),
                Map.entry(
                        "vector",
                        arguments -> vector(
                                arguments,
                                vectorSearchService,
                                output
                        )
                ),
                Map.entry(
                        "vector-compare",
                        arguments -> vectorCompare(
                                arguments,
                                vectorSearchService,
                                output
                        )
                ),
                Map.entry(
                        "documents",
                        ignored -> printDocuments(
                                searchService.documents(),
                                output
                        )
                ),
                Map.entry(
                        "save",
                        ignored -> save(
                                searchService,
                                output
                        )
                ),
                Map.entry(
                        "help",
                        ignored -> printHelp(output)
                ),
                Map.entry(
                        "exit",
                        ignored -> {
                            output.println("Bye.");
                            return false;
                        }
                )
        );

        ConsoleCommand unknownCommand = ignored -> {
            output.println(
                    "Unknown command. "
                            + "Enter help to see available commands."
            );
            return true;
        };

        return new ConsoleApplication(
                new BufferedReader(
                        new InputStreamReader(
                                System.in,
                                StandardCharsets.UTF_8
                        )
                ),
                output,
                commands,
                unknownCommand
        );
    }

    private boolean indexDocument(
            String arguments,
            SearchService searchService,
            PrintStream output
    ) {
        try {
            IndexCommandArguments parsed =
                    IndexCommandArguments.parse(arguments);

            Document document = new Document(
                    parsed.documentId(),
                    parsed.text()
            );

            searchService.index(document);
            output.println(
                    "Indexed document: " + document.id()
            );
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean indexFile(
            String arguments,
            SourceSyncService sourceSyncService,
            PrintStream output
    ) {
        try {
            IndexFileCommandArguments parsed =
                    IndexFileCommandArguments.parse(arguments);
            Path path = parsed.path()
                    .toAbsolutePath()
                    .normalize();
            SourceDescriptor descriptor = new SourceDescriptor(
                    adHocSourceId(path),
                    "tsv",
                    Map.of(
                            "path",
                            path.toString(),
                            "delimiter",
                            "tab",
                            "comment-prefix",
                            "#"
                    )
            );

            printSourceReport(
                    sourceSyncService.sync(
                            descriptor,
                            parsed.parallelism()
                    ),
                    output
            );
        } catch (SourceSyncException exception) {
            output.println(exception.getMessage());
            printSourceReport(exception.report(), output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean printSources(
            SourceSyncService sourceSyncService,
            PrintStream output
    ) {
        List<SourceDescriptor> sources =
                sourceSyncService.sources();

        output.println("Sources (" + sources.size() + "):");

        for (SourceDescriptor source : sources) {
            output.println(
                    "  "
                            + source.sourceId()
                            + " | type="
                            + source.typeId()
                            + " | "
                            + source.properties()
            );
        }

        return true;
    }

    private boolean syncSource(
            String arguments,
            SourceSyncService sourceSyncService,
            PrintStream output
    ) {
        try {
            SourceSyncCommandArguments parsed =
                    SourceSyncCommandArguments.parse(arguments);

            printSourceReport(
                    sourceSyncService.sync(
                            parsed.sourceId(),
                            parsed.parallelism()
                    ),
                    output
            );
        } catch (SourceSyncException exception) {
            output.println(exception.getMessage());
            printSourceReport(exception.report(), output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean printSourceStatus(
            String arguments,
            SourceSyncService sourceSyncService,
            PrintStream output
    ) {
        try {
            String sourceId = requiredSourceId(arguments);

            sourceSyncService.lastReport(sourceId)
                    .ifPresentOrElse(
                            report -> printSourceReport(report, output),
                            () -> output.println(
                                    "No synchronization report for source: "
                                            + sourceId
                            )
                    );
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean search(
            String arguments,
            SearchService searchService,
            PrintStream output
    ) {
        try {
            SearchCommandArguments parsed =
                    SearchCommandArguments.parse(arguments);

            SearchResponse response =
                    searchService.search(
                            parsed.query(),
                            parsed.mode()
                    );

            output.println(
                    "Mode: " + response.mode()
            );
            output.println(
                    "Terms: " + response.terms()
            );
            output.println(
                    "Hits ("
                            + response.hitCount()
                            + "):"
            );

            for (SearchHit hit : response.hits()) {
                Document document = hit.document();

                output.println(
                        "  "
                                + document.id()
                                + " | "
                                + document.text()
                );
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean rank(
            String arguments,
            SearchService searchService,
            PrintStream output
    ) {
        try {
            RankCommandArguments parsed =
                    RankCommandArguments.parse(arguments);

            RankedSearchResponse response =
                    searchService.searchTopK(
                            parsed.query(),
                            parsed.limit()
                    );

            output.println(
                    "Terms: " + response.terms()
            );
            output.println(
                    "Top hits ("
                            + response.hitCount()
                            + "/"
                            + response.limit()
                            + "):"
            );

            int rank = 1;

            for (RankedSearchHit hit : response.hits()) {
                output.printf(
                        Locale.ROOT,
                        "  %d. %s | score=%.6f | %s%n",
                        rank,
                        hit.document().id(),
                        hit.score(),
                        hit.document().text()
                );
                rank++;
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }


    private boolean exact(
            String arguments,
            ExactSearchService exactSearchService,
            PrintStream output
    ) {
        try {
            ExactCommandArguments parsed =
                    ExactCommandArguments.parse(arguments);
            ExactSearchResponse response = exactSearchService.search(
                    parsed.query(),
                    parsed.algorithmId(),
                    parsed.caseSensitive(),
                    parsed.limit()
            );

            printExactResponse(response, output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean exactCompare(
            String arguments,
            ExactSearchService exactSearchService,
            PrintStream output
    ) {
        try {
            ExactCompareCommandArguments parsed =
                    ExactCompareCommandArguments.parse(arguments);

            for (ExactSearchResponse response : exactSearchService
                    .compare(
                            parsed.query(),
                            parsed.caseSensitive(),
                            parsed.limit()
                    )
                    .results()) {
                printExactResponse(response, output);
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private void printExactResponse(
            ExactSearchResponse response,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Exact search: algorithm=%s, hits=%d/%d, matchedDocs=%d, "
                        + "scannedDocs=%d, elapsed=%.3f ms%n",
                response.algorithmId(),
                response.hitCount(),
                response.limit(),
                response.matchedDocumentCount(),
                response.scannedDocumentCount(),
                response.elapsedMillis()
        );

        int rank = 1;
        for (ExactSearchHit hit : response.hits()) {
            output.printf(
                    Locale.ROOT,
                    "  %d. %s | offsets=%d..%d | %s%n",
                    rank,
                    hit.document().id(),
                    hit.startOffset(),
                    hit.endOffset(),
                    hit.snippet()
            );
            rank++;
        }
    }

    private boolean pattern(
            String arguments,
            MultiPatternSearchService multiPatternSearchService,
            PrintStream output
    ) {
        try {
            PatternCommandArguments parsed =
                    PatternCommandArguments.parse(arguments);
            MultiPatternSearchResponse response =
                    multiPatternSearchService.search(
                            parsed.patterns(),
                            parsed.algorithmId(),
                            parsed.caseSensitive(),
                            parsed.limit()
                    );

            printPatternResponse(response, output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean patternCompare(
            String arguments,
            MultiPatternSearchService multiPatternSearchService,
            PrintStream output
    ) {
        try {
            PatternCompareCommandArguments parsed =
                    PatternCompareCommandArguments.parse(arguments);

            for (MultiPatternSearchResponse response :
                    multiPatternSearchService.compare(
                            parsed.patterns(),
                            parsed.caseSensitive(),
                            parsed.limit()
                    )
                    .results()) {
                printPatternResponse(response, output);
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private void printPatternResponse(
            MultiPatternSearchResponse response,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Pattern search: algorithm=%s, patterns=%d, hits=%d/%d, "
                        + "totalMatches=%d, matchedDocs=%d, scannedDocs=%d, "
                        + "elapsed=%.3f ms%n",
                response.algorithmId(),
                response.patterns().size(),
                response.hitCount(),
                response.limit(),
                response.totalMatchCount(),
                response.matchedDocumentCount(),
                response.scannedDocumentCount(),
                response.elapsedMillis()
        );
        output.println("Patterns: " + response.patterns());

        int rank = 1;
        for (MultiPatternSearchHit hit : response.hits()) {
            output.printf(
                    Locale.ROOT,
                    "  %d. %s | pattern=%s | offsets=%d..%d | %s%n",
                    rank,
                    hit.document().id(),
                    hit.pattern(),
                    hit.startOffset(),
                    hit.endOffset(),
                    hit.snippet()
            );
            rank++;
        }
    }

    private boolean context(
            String arguments,
            ContextSearchService contextSearchService,
            PrintStream output
    ) {
        try {
            ContextCommandArguments parsed =
                    ContextCommandArguments.parse(arguments);
            ContextSearchResponse response = contextSearchService.search(
                    parsed.query(),
                    parsed.algorithmId(),
                    parsed.caseSensitive(),
                    parsed.contextWords(),
                    parsed.limit()
            );

            printContextResponse(response, output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean contextCompare(
            String arguments,
            ContextSearchService contextSearchService,
            PrintStream output
    ) {
        try {
            ContextCompareCommandArguments parsed =
                    ContextCompareCommandArguments.parse(arguments);

            for (ContextSearchResponse response : contextSearchService
                    .compare(
                            parsed.query(),
                            parsed.caseSensitive(),
                            parsed.contextWords(),
                            parsed.limit()
                    )
                    .results()) {
                printContextResponse(response, output);
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private void printContextResponse(
            ContextSearchResponse response,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Context search: algorithm=%s, hits=%d/%d, "
                        + "totalMatches=%d, contextWords=%d, "
                        + "matchedDocs=%d, scannedDocs=%d, elapsed=%.3f ms%n",
                response.algorithmId(),
                response.hitCount(),
                response.limit(),
                response.totalMatchCount(),
                response.contextWords(),
                response.matchedDocumentCount(),
                response.scannedDocumentCount(),
                response.elapsedMillis()
        );

        int rank = 1;
        for (ContextSearchHit hit : response.hits()) {
            output.printf(
                    Locale.ROOT,
                    "  %d. %s | offsets=%d..%d | %s  [%s]  %s%n",
                    rank,
                    hit.document().id(),
                    hit.startOffset(),
                    hit.endOffset(),
                    hit.leftContext(),
                    hit.match(),
                    hit.rightContext()
            );
            rank++;
        }
    }

    private boolean similar(
            String arguments,
            SimilaritySearchService similaritySearchService,
            PrintStream output
    ) {
        try {
            SimilarityCommandArguments parsed =
                    SimilarityCommandArguments.parse(arguments);
            SimilaritySearchResponse response =
                    similaritySearchService.search(
                            parsed.algorithmId(),
                            parsed.minScore(),
                            parsed.limit()
                    );

            printSimilarityResponse(response, output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean similarCompare(
            String arguments,
            SimilaritySearchService similaritySearchService,
            PrintStream output
    ) {
        try {
            SimilarityCompareCommandArguments parsed =
                    SimilarityCompareCommandArguments.parse(arguments);

            for (SimilaritySearchResponse response : similaritySearchService
                    .compare(
                            parsed.minScore(),
                            parsed.limit()
                    )
                    .results()) {
                printSimilarityResponse(response, output);
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private void printSimilarityResponse(
            SimilaritySearchResponse response,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Similarity search: algorithm=%s, hits=%d/%d, "
                        + "matchedPairs=%d, comparedPairs=%d, docs=%d, "
                        + "minScore=%.3f, elapsed=%.3f ms%n",
                response.algorithmId(),
                response.hitCount(),
                response.limit(),
                response.matchedPairCount(),
                response.comparedPairCount(),
                response.scannedDocumentCount(),
                response.minScore(),
                response.elapsedMillis()
        );

        int rank = 1;
        for (SimilarDocumentHit hit : response.hits()) {
            output.printf(
                    Locale.ROOT,
                    "  %d. %s <-> %s | score=%.6f | %s%n",
                    rank,
                    hit.firstDocument().id(),
                    hit.secondDocument().id(),
                    hit.score(),
                    hit.metric()
            );
            rank++;
        }
    }

    private boolean corpusStats(
            String arguments,
            CorpusStatisticsService corpusStatisticsService,
            PrintStream output
    ) {
        try {
            CorpusStatisticsCommandArguments parsed =
                    CorpusStatisticsCommandArguments.parse(arguments);
            CorpusStatisticsResponse response =
                    corpusStatisticsService.analyze(
                            parsed.algorithmId(),
                            parsed.topTerms()
                    );

            printCorpusStatisticsResponse(response, output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean corpusStatsCompare(
            String arguments,
            CorpusStatisticsService corpusStatisticsService,
            PrintStream output
    ) {
        try {
            CorpusStatisticsCompareCommandArguments parsed =
                    CorpusStatisticsCompareCommandArguments.parse(arguments);

            for (CorpusStatisticsResponse response : corpusStatisticsService
                    .compare(parsed.topTerms())
                    .results()) {
                printCorpusStatisticsResponse(response, output);
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private void printCorpusStatisticsResponse(
            CorpusStatisticsResponse response,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Corpus statistics: algorithm=%s, docs=%d, tokens=%d, "
                        + "unique≈%d, top=%d/%d, memory≈%d bytes, "
                        + "elapsed=%.3f ms%n",
                response.algorithmId(),
                response.documentCount(),
                response.totalTokenCount(),
                response.uniqueTermEstimate(),
                response.topTermCount(),
                response.topTermLimit(),
                response.memoryBytesApprox(),
                response.elapsedMillis()
        );
        output.println("  " + response.summary());

        int rank = 1;
        for (CorpusTermStat term : response.topTerms()) {
            output.printf(
                    Locale.ROOT,
                    "  %d. %s -> %d%n",
                    rank,
                    term.term(),
                    term.count()
            );
            rank++;
        }
    }

    private boolean vector(
            String arguments,
            VectorSearchService vectorSearchService,
            PrintStream output
    ) {
        try {
            VectorCommandArguments parsed =
                    VectorCommandArguments.parse(arguments);
            VectorSearchResponse response = vectorSearchService.search(
                    parsed.query(),
                    parsed.algorithmId(),
                    parsed.limit()
            );

            printVectorSearchResponse(response, output);
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private boolean vectorCompare(
            String arguments,
            VectorSearchService vectorSearchService,
            PrintStream output
    ) {
        try {
            VectorCompareCommandArguments parsed =
                    VectorCompareCommandArguments.parse(arguments);

            for (VectorSearchResponse response : vectorSearchService
                    .compare(parsed.query(), parsed.limit())
                    .results()) {
                printVectorSearchResponse(response, output);
            }
        } catch (IllegalArgumentException exception) {
            output.println(exception.getMessage());
        }

        return true;
    }

    private void printVectorSearchResponse(
            VectorSearchResponse response,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Vector search: algorithm=%s, query=\"%s\", "
                        + "hits=%d/%d, docs=%d, elapsed=%.3f ms%n",
                response.algorithmId(),
                response.query(),
                response.hitCount(),
                response.limit(),
                response.scannedDocumentCount(),
                response.elapsedMillis()
        );
        output.println("  " + response.summary());

        int rank = 1;
        for (VectorSearchHit hit : response.hits()) {
            output.printf(
                    Locale.ROOT,
                    "  %d. %s | score=%.6f | %s%n",
                    rank,
                    hit.document().id(),
                    hit.score(),
                    hit.explanation()
            );
            output.println(
                    "     " + preview(hit.document().text(), 120)
            );
            rank++;
        }
    }

    private boolean printDocuments(
            List<Document> documents,
            PrintStream output
    ) {
        output.println(
                "Documents ("
                        + documents.size()
                        + "):"
        );

        for (Document document : documents) {
            output.println(
                    "  "
                            + document.id()
                            + " | "
                            + document.text().length()
                            + " chars | "
                            + preview(document.text(), 160)
            );
        }

        return true;
    }

    private String preview(String text, int limit) {
        String normalized = text.replaceAll("\\s+", " ").trim();

        if (normalized.length() <= limit) {
            return normalized;
        }

        return normalized.substring(0, limit).trim() + "…";
    }

    private boolean save(
            SearchService searchService,
            PrintStream output
    ) {
        SearchStorageReport report =
                searchService.save();

        output.println(
                "Saved "
                        + report.documentCount()
                        + " documents to "
                        + report.location()
        );

        return true;
    }

    private void printSourceReport(
            SourceSyncReport report,
            PrintStream output
    ) {
        output.printf(
                Locale.ROOT,
                "Source %s: scanned=%d, indexed=%d, skipped=%d, "
                        + "failed=%d, batches=%d%n",
                report.sourceId(),
                report.scannedCount(),
                report.indexedCount(),
                report.skippedCount(),
                report.failedCount(),
                report.batchCount()
        );
        output.printf(
                Locale.ROOT,
                "  analysis: %.3f ms%n",
                report.analysisMillis()
        );
        output.printf(
                Locale.ROOT,
                "  merge:    %.3f ms%n",
                report.mergeMillis()
        );
        output.printf(
                Locale.ROOT,
                "  save:     %.3f ms%n",
                report.saveMillis()
        );
        output.printf(
                Locale.ROOT,
                "  total:    %.3f ms%n",
                report.totalMillis()
        );

        for (SourceScanError error : report.errors()) {
            output.println(
                    "  error "
                            + error.itemReference()
                            + ": "
                            + error.message()
            );
        }
    }

    private String adHocSourceId(Path path) {
        String fileName = path.getFileName() == null
                ? "documents"
                : path.getFileName().toString();
        String normalizedName = fileName
                .replaceAll("[^A-Za-z0-9._-]", "-");
        String pathHash = Integer.toUnsignedString(
                path.toString().hashCode(),
                16
        );

        return "file-" + normalizedName + "-" + pathHash;
    }

    private String requiredSourceId(String arguments) {
        if (arguments == null || arguments.isBlank()) {
            throw new IllegalArgumentException(
                    "Usage: source-status <source-id>"
            );
        }

        return arguments.trim();
    }

    private boolean printHelp(PrintStream output) {
        output.println("Available commands:");
        output.println(
                "  index <document-id> <text>"
        );
        output.println(
                "  index-file <positive-threads> <tsv-path>"
        );
        output.println("  sources");
        output.println(
                "  source-sync <source-id> <positive-threads>"
        );
        output.println(
                "  source-status <source-id>"
        );
        output.println(
                "  search and <query>"
        );
        output.println(
                "  search or <query>"
        );
        output.println(
                "  rank <positive-limit> <query>"
        );
        output.println(
                "  exact <algorithm-id> <positive-limit> <case-sensitive:true|false> <phrase>"
        );
        output.println(
                "  exact-compare <positive-limit> <case-sensitive:true|false> <phrase>"
        );
        output.println(
                "  pattern <algorithm-id> <positive-limit> <case-sensitive:true|false> <pattern1,pattern2,...>"
        );
        output.println(
                "  pattern-compare <positive-limit> <case-sensitive:true|false> <pattern1,pattern2,...>"
        );
        output.println(
                "  context <algorithm-id> <positive-limit> <case-sensitive:true|false> <positive-context-words> <word-or-phrase>"
        );
        output.println(
                "  context-compare <positive-limit> <case-sensitive:true|false> <positive-context-words> <word-or-phrase>"
        );
        output.println(
                "  similar <algorithm-id> <positive-limit> <min-score:0..1>"
        );
        output.println(
                "  similar-compare <positive-limit> <min-score:0..1>"
        );
        output.println(
                "  stats <algorithm-id> <positive-top-terms>"
        );
        output.println(
                "  stats-compare <positive-top-terms>"
        );
        output.println(
                "  vector <algorithm-id> <positive-limit> <query>"
        );
        output.println(
                "  vector-compare <positive-limit> <query>"
        );
        output.println("  documents");
        output.println("  save");
        output.println("  help");
        output.println("  exit");
        return true;
    }
}
