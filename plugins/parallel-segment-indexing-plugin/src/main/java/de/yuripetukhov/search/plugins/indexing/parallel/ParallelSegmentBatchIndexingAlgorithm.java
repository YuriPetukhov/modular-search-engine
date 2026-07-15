package de.yuripetukhov.search.plugins.indexing.parallel;

import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.AnalyzedDocumentSegment;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public final class ParallelSegmentBatchIndexingAlgorithm
        implements BatchIndexingAlgorithm, AutoCloseable {

    private static final int DEFAULT_MAX_THREADS = 8;
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 5L;

    private final int maxThreads;
    private final ExecutorService executor;
    private final ReadWriteLock lifecycleLock =
            new ReentrantReadWriteLock();

    private boolean closed;

    public ParallelSegmentBatchIndexingAlgorithm() {
        this(DEFAULT_MAX_THREADS);
    }

    public ParallelSegmentBatchIndexingAlgorithm(int maxThreads) {
        this(
                maxThreads,
                Executors.newFixedThreadPool(
                        requirePositive(maxThreads),
                        new IndexingThreadFactory()
                )
        );
    }

    ParallelSegmentBatchIndexingAlgorithm(
            int maxThreads,
            ExecutorService executor
    ) {
        this.maxThreads = requirePositive(maxThreads);
        this.executor = Objects.requireNonNull(
                executor,
                "Executor service must not be null"
        );
    }

    @Override
    public BatchAnalysisResult buildSegments(
            List<Document> documents,
            TextAnalysisService textAnalysisService,
            int parallelism
    ) {
        Lock operationLock = lifecycleLock.readLock();
        operationLock.lock();

        try {
            ensureOpen();
            return doBuildSegments(
                    documents,
                    textAnalysisService,
                    parallelism
            );
        } finally {
            operationLock.unlock();
        }
    }

    private BatchAnalysisResult doBuildSegments(
            List<Document> documents,
            TextAnalysisService textAnalysisService,
            int parallelism
    ) {
        Objects.requireNonNull(
                documents,
                "Documents must not be null"
        );
        Objects.requireNonNull(
                textAnalysisService,
                "Text analysis service must not be null"
        );

        if (parallelism <= 0) {
            throw new IllegalArgumentException(
                    "Parallelism must be positive"
            );
        }

        List<Document> input = List.copyOf(documents);

        if (input.isEmpty()) {
            return BatchAnalysisResult.empty(parallelism);
        }

        int workerCount = Math.min(
                Math.min(parallelism, input.size()),
                maxThreads
        );

        long startedAt = System.nanoTime();

        if (workerCount == 1) {
            AnalyzedDocumentSegment segment = buildSegment(
                    0,
                    0,
                    input.size(),
                    input,
                    textAnalysisService
            );

            return new BatchAnalysisResult(
                    List.of(segment),
                    parallelism,
                    1,
                    System.nanoTime() - startedAt
            );
        }

        try {
            List<Callable<AnalyzedDocumentSegment>> tasks =
                    createTasks(
                            input,
                            textAnalysisService,
                            workerCount
                    );

            List<Future<AnalyzedDocumentSegment>> futures =
                    executor.invokeAll(tasks);

            List<AnalyzedDocumentSegment> segments =
                    new ArrayList<>(workerCount);

            for (Future<AnalyzedDocumentSegment> future : futures) {
                segments.add(future.get());
            }

            return new BatchAnalysisResult(
                    segments,
                    parallelism,
                    workerCount,
                    System.nanoTime() - startedAt
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new BatchIndexingException(
                    "Parallel document analysis was interrupted",
                    exception
            );
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();

            throw new BatchIndexingException(
                    "Parallel document analysis failed",
                    cause == null ? exception : cause
            );
        }
    }

    private List<Callable<AnalyzedDocumentSegment>> createTasks(
            List<Document> input,
            TextAnalysisService textAnalysisService,
            int workerCount
    ) {
        List<Callable<AnalyzedDocumentSegment>> tasks =
                new ArrayList<>(workerCount);

        for (int segmentNumber = 0;
             segmentNumber < workerCount;
             segmentNumber++) {

            int fromIndex = segmentNumber
                    * input.size()
                    / workerCount;

            int toIndex = (segmentNumber + 1)
                    * input.size()
                    / workerCount;

            int currentSegmentNumber = segmentNumber;

            tasks.add(() -> buildSegment(
                    currentSegmentNumber,
                    fromIndex,
                    toIndex,
                    input,
                    textAnalysisService
            ));
        }

        return tasks;
    }

    private AnalyzedDocumentSegment buildSegment(
            int segmentNumber,
            int fromIndex,
            int toIndex,
            List<Document> input,
            TextAnalysisService textAnalysisService
    ) {
        List<AnalyzedDocument> analyzedDocuments =
                new ArrayList<>(toIndex - fromIndex);

        for (int inputOrder = fromIndex;
             inputOrder < toIndex;
             inputOrder++) {

            Document document = input.get(inputOrder);

            analyzedDocuments.add(
                    new AnalyzedDocument(
                            inputOrder,
                            document,
                            textAnalysisService
                                    .analyze(document.text())
                                    .tokens()
                    )
            );
        }

        return new AnalyzedDocumentSegment(
                segmentNumber,
                analyzedDocuments
        );
    }

    @Override
    public void close() {
        Lock closeLock = lifecycleLock.writeLock();
        closeLock.lock();

        try {
            if (closed) {
                return;
            }

            closed = true;
            executor.shutdown();

            try {
                if (!executor.awaitTermination(
                        SHUTDOWN_TIMEOUT_SECONDS,
                        TimeUnit.SECONDS
                )) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException exception) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        } finally {
            closeLock.unlock();
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new BatchIndexingException(
                    "Parallel segment indexing algorithm is closed"
            );
        }
    }

    private static int requirePositive(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Maximum thread count must be positive"
            );
        }

        return value;
    }

    private static final class IndexingThreadFactory
            implements ThreadFactory {

        private static final AtomicInteger POOL_SEQUENCE =
                new AtomicInteger();

        private final int poolNumber =
                POOL_SEQUENCE.incrementAndGet();

        private final AtomicInteger threadSequence =
                new AtomicInteger();

        @Override
        public Thread newThread(Runnable task) {
            Thread thread = new Thread(
                    task,
                    "search-segment-pool-"
                            + poolNumber
                            + "-worker-"
                            + threadSequence.incrementAndGet()
            );

            thread.setDaemon(true);
            return thread;
        }
    }
}
