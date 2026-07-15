package de.yuripetukhov.search.core;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.AnalyzedDocumentSegment;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.core.service.BasicSearchServiceFactory;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.storage.SearchStateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasicSearchServiceConcurrencyTest {

    @Test
    @Timeout(5)
    void twoBooleanSearchesCanEnterIndexConcurrently()
            throws Exception {

        ConcurrentReadIndex index = new ConcurrentReadIndex();
        SearchService service = newService(
                new SequentialBatchIndexingAlgorithm(),
                index
        );

        service.index(new Document("d1", "java algorithms"));
        index.requireTwoConcurrentReaders();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Future<?> first = executor.submit(() ->
                    service.search("java", SearchMode.AND)
            );
            Future<?> second = executor.submit(() ->
                    service.search("algorithms", SearchMode.AND)
            );

            first.get(3, TimeUnit.SECONDS);
            second.get(3, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @Timeout(5)
    void searchWaitsWhileBatchIndexingHoldsWriteAccess()
            throws Exception {

        BlockingBatchIndexingAlgorithm batchIndexer =
                new BlockingBatchIndexingAlgorithm();
        ObservableReadIndex index = new ObservableReadIndex();
        SearchService service = newService(batchIndexer, index);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Future<?> indexing = executor.submit(() ->
                    service.indexBatch(
                            List.of(new Document("d1", "java")),
                            1
                    )
            );

            assertTrue(
                    batchIndexer.started.await(
                            2,
                            TimeUnit.SECONDS
                    )
            );

            CountDownLatch searchTaskReady = new CountDownLatch(1);
            Future<?> search = executor.submit(() -> {
                searchTaskReady.countDown();
                service.search("java", SearchMode.AND);
            });

            assertTrue(
                    searchTaskReady.await(2, TimeUnit.SECONDS)
            );
            assertFalse(
                    index.searchEntered.await(
                            150,
                            TimeUnit.MILLISECONDS
                    ),
                    "Search must wait for the batch write operation"
            );

            batchIndexer.release.countDown();

            assertTrue(
                    index.searchEntered.await(
                            2,
                            TimeUnit.SECONDS
                    )
            );
            indexing.get(2, TimeUnit.SECONDS);
            search.get(2, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private SearchService newService(
            BatchIndexingAlgorithm batchIndexingAlgorithm,
            InvertedIndexAlgorithm invertedIndex
    ) {
        return new BasicSearchServiceFactory().create(
                new SimpleTextAnalysisService(),
                batchIndexingAlgorithm,
                invertedIndex,
                new NoOpStatisticsIndex(),
                (documentId, queryTerms, statistics) -> 1.0,
                new PassThroughTopK(),
                new EmptyStateStore(),
                false,
                false
        );
    }

    private static final class SimpleTextAnalysisService
            implements TextAnalysisService {

        @Override
        public TextAnalysisResult analyze(String text) {
            List<String> tokens = List.of(
                            text.toLowerCase(Locale.ROOT)
                                    .split("[^\\p{L}\\p{N}]+")
                    )
                    .stream()
                    .filter(token -> !token.isBlank())
                    .toList();

            return new TextAnalysisResult(text, tokens);
        }
    }

    private static final class SequentialBatchIndexingAlgorithm
            implements BatchIndexingAlgorithm {

        @Override
        public BatchAnalysisResult buildSegments(
                List<Document> documents,
                TextAnalysisService analysisService,
                int parallelism
        ) {
            if (documents.isEmpty()) {
                return BatchAnalysisResult.empty(parallelism);
            }

            List<AnalyzedDocument> analyzed =
                    java.util.stream.IntStream
                            .range(0, documents.size())
                            .mapToObj(index -> {
                                Document document = documents.get(index);
                                return new AnalyzedDocument(
                                        index,
                                        document,
                                        analysisService
                                                .analyze(document.text())
                                                .tokens()
                                );
                            })
                            .toList();

            return new BatchAnalysisResult(
                    List.of(new AnalyzedDocumentSegment(0, analyzed)),
                    parallelism,
                    1,
                    1L
            );
        }
    }

    private static final class BlockingBatchIndexingAlgorithm
            implements BatchIndexingAlgorithm {

        private final CountDownLatch started =
                new CountDownLatch(1);
        private final CountDownLatch release =
                new CountDownLatch(1);

        @Override
        public BatchAnalysisResult buildSegments(
                List<Document> documents,
                TextAnalysisService analysisService,
                int parallelism
        ) {
            started.countDown();

            try {
                if (!release.await(2, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Timed out waiting to release indexing"
                    );
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(exception);
            }

            return BatchAnalysisResult.empty(parallelism);
        }
    }

    private static final class ConcurrentReadIndex
            implements InvertedIndexAlgorithm {

        private volatile CyclicBarrier readBarrier;

        private void requireTwoConcurrentReaders() {
            readBarrier = new CyclicBarrier(2);
        }

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {

        }

        @Override
        public List<String> search(
                List<String> terms,
                SearchMode mode
        ) {
            CyclicBarrier barrier = readBarrier;

            if (barrier != null) {
                try {
                    barrier.await(2, TimeUnit.SECONDS);
                } catch (Exception exception) {
                    throw new IllegalStateException(
                            "Searches did not run concurrently",
                            exception
                    );
                }
            }

            return List.of("d1");
        }

        @Override
        public long countMatches(
                List<String> terms,
                SearchMode mode
        ) {
            return search(terms, mode).size();
        }

        @Override
        public int documentCount() {
            return 1;
        }
    }

    private static final class ObservableReadIndex
            implements InvertedIndexAlgorithm {

        private final CountDownLatch searchEntered =
                new CountDownLatch(1);

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {
        }

        @Override
        public List<String> search(
                List<String> terms,
                SearchMode mode
        ) {
            searchEntered.countDown();
            return List.of();
        }

        @Override
        public long countMatches(
                List<String> terms,
                SearchMode mode
        ) {
            return search(terms, mode).size();
        }

        @Override
        public int documentCount() {
            return 0;
        }
    }

    private static final class NoOpStatisticsIndex
            implements TermStatisticsIndexAlgorithm {

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {
        }

        @Override
        public List<String> candidateDocumentIds(
                List<String> terms
        ) {
            return List.of();
        }

        @Override
        public int documentCount() {
            return 0;
        }

        @Override
        public double averageDocumentLength() {
            return 0.0;
        }

        @Override
        public int documentLength(String documentId) {
            return 0;
        }

        @Override
        public int termFrequency(
                String term,
                String documentId
        ) {
            return 0;
        }

        @Override
        public int documentFrequency(String term) {
            return 0;
        }
    }

    private static final class PassThroughTopK
            implements TopKAlgorithm {

        @Override
        public List<ScoredDocument> select(
                List<ScoredDocument> candidates,
                int limit
        ) {
            return candidates.stream().limit(limit).toList();
        }
    }

    private static final class EmptyStateStore
            implements SearchStateStore {

        @Override
        public SearchStateSnapshot load() {
            return new SearchStateSnapshot(List.of());
        }

        @Override
        public void save(SearchStateSnapshot snapshot) {
        }

        @Override
        public String location() {
            return "memory:test";
        }
    }
}
