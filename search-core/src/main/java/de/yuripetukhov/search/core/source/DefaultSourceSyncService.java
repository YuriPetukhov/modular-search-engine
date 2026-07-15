package de.yuripetukhov.search.core.source;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocumentItem;
import de.yuripetukhov.search.api.source.SourceErrorItem;
import de.yuripetukhov.search.api.source.SourceScanError;
import de.yuripetukhov.search.api.source.SourceScanItem;
import de.yuripetukhov.search.api.source.SourceScanRequest;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;
import de.yuripetukhov.search.spi.source.SourceScan;
import de.yuripetukhov.search.spi.source.SourceSyncException;
import de.yuripetukhov.search.spi.source.SourceSyncService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public final class DefaultSourceSyncService
        implements SourceSyncService {

    private static final int DEFAULT_MAX_REPORTED_ERRORS = 100;

    private final SourceRegistry sourceRegistry;
    private final DocumentSourceProviderResolver providerResolver;
    private final SearchService searchService;
    private final SourceDocumentNormalizer normalizer;
    private final int batchSize;
    private final int maxReportedErrors;
    private final Map<String, SourceSyncReport> lastReports =
            new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> sourceLocks =
            new ConcurrentHashMap<>();

    public DefaultSourceSyncService(
            SourceRegistry sourceRegistry,
            DocumentSourceProviderResolver providerResolver,
            SearchService searchService,
            SourceDocumentNormalizer normalizer,
            int batchSize
    ) {
        this(
                sourceRegistry,
                providerResolver,
                searchService,
                normalizer,
                batchSize,
                DEFAULT_MAX_REPORTED_ERRORS
        );
    }

    DefaultSourceSyncService(
            SourceRegistry sourceRegistry,
            DocumentSourceProviderResolver providerResolver,
            SearchService searchService,
            SourceDocumentNormalizer normalizer,
            int batchSize,
            int maxReportedErrors
    ) {
        this.sourceRegistry = Objects.requireNonNull(
                sourceRegistry,
                "Source registry must not be null"
        );
        this.providerResolver = Objects.requireNonNull(
                providerResolver,
                "Source provider resolver must not be null"
        );
        this.searchService = Objects.requireNonNull(
                searchService,
                "Search service must not be null"
        );
        this.normalizer = Objects.requireNonNull(
                normalizer,
                "Source document normalizer must not be null"
        );

        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "Source sync batch size must be positive"
            );
        }
        if (maxReportedErrors <= 0) {
            throw new IllegalArgumentException(
                    "Maximum reported errors must be positive"
            );
        }

        this.batchSize = batchSize;
        this.maxReportedErrors = maxReportedErrors;
    }

    @Override
    public List<SourceDescriptor> sources() {
        return sourceRegistry.findAll();
    }

    @Override
    public SourceSyncReport sync(
            String sourceId,
            int parallelism
    ) {
        SourceDescriptor descriptor = sourceRegistry
                .find(sourceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown document source: " + sourceId
                ));

        return sync(descriptor, parallelism);
    }

    @Override
    public SourceSyncReport sync(
            SourceDescriptor descriptor,
            int parallelism
    ) {
        Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );

        if (parallelism <= 0) {
            throw new IllegalArgumentException(
                    "Parallelism must be positive"
            );
        }

        ReentrantLock lock = sourceLocks.computeIfAbsent(
                descriptor.sourceId(),
                ignored -> new ReentrantLock(true)
        );

        lock.lock();
        try {
            return performSync(descriptor, parallelism);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Optional<SourceSyncReport> lastReport(
            String sourceId
    ) {
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException(
                    "Source ID must not be blank"
            );
        }

        return Optional.ofNullable(
                lastReports.get(sourceId.trim())
        );
    }

    private SourceSyncReport performSync(
            SourceDescriptor descriptor,
            int parallelism
    ) {
        long startedAt = System.nanoTime();
        SyncAccumulator accumulator = new SyncAccumulator(
                descriptor.sourceId(),
                startedAt,
                maxReportedErrors
        );
        List<Document> batch = new ArrayList<>(batchSize);

        try {
            DocumentSourceProvider provider =
                    providerResolver.resolve(
                            descriptor.typeId()
                    );

            if (!descriptor.typeId().equals(provider.typeId())) {
                throw new IllegalStateException(
                        "Document source provider ID mismatch: expected "
                                + descriptor.typeId()
                                + ", got "
                                + provider.typeId()
                );
            }

            try (DocumentSource source = provider.create(descriptor);
                 SourceScan scan = source.openScan(
                         SourceScanRequest.fullScan()
                 )) {

                while (scan.hasNext()) {
                    SourceScanItem item = scan.next();
                    accumulator.scanned++;

                    if (item instanceof SourceErrorItem errorItem) {
                        accumulator.recordError(errorItem.error());
                        continue;
                    }

                    SourceDocumentItem documentItem =
                            (SourceDocumentItem) item;

                    try {
                        batch.add(normalizer.normalize(
                                descriptor,
                                documentItem.document()
                        ));
                    } catch (RuntimeException exception) {
                        accumulator.recordError(
                                new SourceScanError(
                                        descriptor.sourceId(),
                                        documentItem.document()
                                                .externalId(),
                                        exception.getMessage() == null
                                                ? exception.getClass()
                                                .getSimpleName()
                                                : exception.getMessage()
                                )
                        );
                        continue;
                    }

                    if (batch.size() == batchSize) {
                        flushBatch(
                                batch,
                                parallelism,
                                accumulator
                        );
                    }
                }

                flushBatch(
                        batch,
                        parallelism,
                        accumulator
                );
            }

            SourceSyncReport report = accumulator.finish();
            lastReports.put(descriptor.sourceId(), report);
            return report;
        } catch (RuntimeException exception) {
            accumulator.recordError(
                    new SourceScanError(
                            descriptor.sourceId(),
                            "source",
                            errorMessage(exception)
                    )
            );
            SourceSyncReport report = accumulator.finish();
            lastReports.put(descriptor.sourceId(), report);

            throw new SourceSyncException(
                    "Failed to synchronize source: "
                            + descriptor.sourceId(),
                    report,
                    exception
            );
        }
    }

    private void flushBatch(
            List<Document> batch,
            int parallelism,
            SyncAccumulator accumulator
    ) {
        if (batch.isEmpty()) {
            return;
        }

        BatchIndexingReport report = searchService.indexBatch(
                List.copyOf(batch),
                parallelism
        );

        accumulator.indexed += report.documentCount();
        accumulator.batchCount++;
        accumulator.analysisNanos += report.analysisNanos();
        accumulator.mergeNanos += report.mergeNanos();
        accumulator.saveNanos += report.saveNanos();
        batch.clear();
    }

    private String errorMessage(RuntimeException exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }

        return message;
    }

    private static final class SyncAccumulator {

        private final String sourceId;
        private final long startedAt;
        private final int maxReportedErrors;
        private final List<SourceScanError> errors =
                new ArrayList<>();

        private long scanned;
        private long indexed;
        private long skipped;
        private long failed;
        private int batchCount;
        private long analysisNanos;
        private long mergeNanos;
        private long saveNanos;

        private SyncAccumulator(
                String sourceId,
                long startedAt,
                int maxReportedErrors
        ) {
            this.sourceId = sourceId;
            this.startedAt = startedAt;
            this.maxReportedErrors = maxReportedErrors;
        }

        private void recordError(SourceScanError error) {
            failed++;

            if (errors.size() < maxReportedErrors) {
                errors.add(error);
            }
        }

        private SourceSyncReport finish() {
            return new SourceSyncReport(
                    sourceId,
                    scanned,
                    indexed,
                    skipped,
                    failed,
                    batchCount,
                    analysisNanos,
                    mergeNanos,
                    saveNanos,
                    System.nanoTime() - startedAt,
                    errors
            );
        }
    }
}
