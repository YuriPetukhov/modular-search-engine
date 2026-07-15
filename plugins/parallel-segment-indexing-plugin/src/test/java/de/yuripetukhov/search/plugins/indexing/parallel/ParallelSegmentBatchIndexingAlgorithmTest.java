package de.yuripetukhov.search.plugins.indexing.parallel;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.indexing.BatchIndexingException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParallelSegmentBatchIndexingAlgorithmTest {

    private final TextAnalysisService analyzer = text ->
            new TextAnalysisResult(
                    text,
                    List.of(text.toLowerCase())
            );

    @Test
    void shouldPreserveInputOrderAcrossSegments() {
        try (ParallelSegmentBatchIndexingAlgorithm algorithm =
                     new ParallelSegmentBatchIndexingAlgorithm(8)) {

            List<Document> documents = List.of(
                    new Document("d1", "ONE"),
                    new Document("d2", "TWO"),
                    new Document("d3", "THREE"),
                    new Document("d4", "FOUR"),
                    new Document("d5", "FIVE")
            );

            BatchAnalysisResult result = algorithm.buildSegments(
                    documents,
                    analyzer,
                    3
            );

            List<AnalyzedDocument> flattened = result.segments()
                    .stream()
                    .flatMap(segment ->
                            segment.documents().stream())
                    .toList();

            assertEquals(3, result.workerCount());
            assertEquals(3, result.segments().size());
            assertEquals(
                    List.of("d1", "d2", "d3", "d4", "d5"),
                    flattened.stream()
                            .map(analyzed ->
                                    analyzed.document().id())
                            .toList()
            );
            assertEquals(
                    List.of(0, 1, 2, 3, 4),
                    flattened.stream()
                            .map(AnalyzedDocument::inputOrder)
                            .toList()
            );
        }
    }

    @Test
    void shouldNotCreateMoreWorkersThanDocuments() {
        try (ParallelSegmentBatchIndexingAlgorithm algorithm =
                     new ParallelSegmentBatchIndexingAlgorithm(8)) {

            BatchAnalysisResult result = algorithm.buildSegments(
                    List.of(
                            new Document("d1", "one"),
                            new Document("d2", "two")
                    ),
                    analyzer,
                    8
            );

            assertEquals(2, result.workerCount());
            assertEquals(2, result.segments().size());
        }
    }

    @Test
    void shouldLimitWorkersByConfiguredMaximum() {
        try (ParallelSegmentBatchIndexingAlgorithm algorithm =
                     new ParallelSegmentBatchIndexingAlgorithm(2)) {

            BatchAnalysisResult result = algorithm.buildSegments(
                    List.of(
                            new Document("d1", "one"),
                            new Document("d2", "two"),
                            new Document("d3", "three"),
                            new Document("d4", "four")
                    ),
                    analyzer,
                    8
            );

            assertEquals(8, result.requestedParallelism());
            assertEquals(2, result.workerCount());
            assertEquals(2, result.segments().size());
        }
    }

    @Test
    void shouldReturnEmptyResultForEmptyBatch() {
        try (ParallelSegmentBatchIndexingAlgorithm algorithm =
                     new ParallelSegmentBatchIndexingAlgorithm(8)) {

            BatchAnalysisResult result = algorithm.buildSegments(
                    List.of(),
                    analyzer,
                    4
            );

            assertEquals(0, result.documentCount());
            assertEquals(0, result.workerCount());
            assertEquals(List.of(), result.segments());
        }
    }

    @Test
    void shouldRejectNonPositiveParallelism() {
        try (ParallelSegmentBatchIndexingAlgorithm algorithm =
                     new ParallelSegmentBatchIndexingAlgorithm(8)) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> algorithm.buildSegments(
                            List.of(new Document("d1", "one")),
                            analyzer,
                            0
                    )
            );
        }
    }

    @Test
    void shouldReuseExecutorUntilAlgorithmIsClosed() {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        ParallelSegmentBatchIndexingAlgorithm algorithm =
                new ParallelSegmentBatchIndexingAlgorithm(
                        2,
                        executor
                );

        try {
            List<Document> documents = List.of(
                    new Document("d1", "one"),
                    new Document("d2", "two"),
                    new Document("d3", "three"),
                    new Document("d4", "four")
            );

            algorithm.buildSegments(documents, analyzer, 2);
            assertFalse(executor.isShutdown());

            algorithm.buildSegments(documents, analyzer, 2);
            assertFalse(executor.isShutdown());
        } finally {
            algorithm.close();
        }

        assertTrue(executor.isShutdown());
    }

    @Test
    void shouldRejectWorkAfterClose() {
        ParallelSegmentBatchIndexingAlgorithm algorithm =
                new ParallelSegmentBatchIndexingAlgorithm(2);

        algorithm.close();
        algorithm.close();

        assertThrows(
                BatchIndexingException.class,
                () -> algorithm.buildSegments(
                        List.of(new Document("d1", "one")),
                        analyzer,
                        1
                )
        );
    }

    @Test
    void shouldRejectNonPositiveMaximumThreadCount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ParallelSegmentBatchIndexingAlgorithm(0)
        );
    }
}
