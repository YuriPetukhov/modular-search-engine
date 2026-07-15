package de.yuripetukhov.search.benchmark;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.plugins.indexing.parallel.ParallelSegmentBatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
@State(Scope.Benchmark)
public class ParallelIndexingJmhBenchmark {

    private static final String TOKEN_SEPARATOR =
            "[^\\p{L}\\p{N}]+";

    @Param({"1000", "10000"})
    private int documentCount;

    @Param({"1", "2", "4", "8"})
    private int parallelism;

    private List<Document> documents;
    private TextAnalysisService textAnalysisService;
    private ParallelSegmentBatchIndexingAlgorithm reusedAlgorithm;

    @Setup
    public void setUp() {
        documents = IntStream.range(0, documentCount)
                .mapToObj(index -> new Document(
                        "doc-" + index,
                        createText(index)
                ))
                .toList();

        textAnalysisService = text ->
                new TextAnalysisResult(
                        text,
                        Arrays.stream(
                                        text.toLowerCase(Locale.ROOT)
                                                .split(TOKEN_SEPARATOR)
                                )
                                .filter(token ->
                                        !token.isBlank())
                                .toList()
                );

        reusedAlgorithm =
                new ParallelSegmentBatchIndexingAlgorithm(
                        parallelism
                );
    }

    @TearDown
    public void tearDown() {
        reusedAlgorithm.close();
    }

    @Benchmark
    public BatchAnalysisResult buildWithReusedExecutor() {
        return reusedAlgorithm.buildSegments(
                documents,
                textAnalysisService,
                parallelism
        );
    }

    @Benchmark
    public BatchAnalysisResult buildWithColdExecutor() {
        try (ParallelSegmentBatchIndexingAlgorithm algorithm =
                     new ParallelSegmentBatchIndexingAlgorithm(
                             parallelism
                     )) {
            return algorithm.buildSegments(
                    documents,
                    textAnalysisService,
                    parallelism
            );
        }
    }

    private String createText(int documentIndex) {
        StringBuilder text = new StringBuilder(512);

        for (int term = 0; term < 60; term++) {
            if (term > 0) {
                text.append(' ');
            }

            text.append("term")
                    .append(
                            (documentIndex * 31 + term * 17)
                                    % 2000
                    );
        }

        return text.toString();
    }
}
