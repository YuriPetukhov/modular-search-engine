package de.yuripetukhov.search.core.indexing;

import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.core.document.DocumentRepository;
import de.yuripetukhov.search.core.persistence.SearchStateManager;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class IndexingCoordinator {

    private final TextAnalysisService textAnalysisService;
    private final BatchIndexingAlgorithm batchIndexingAlgorithm;
    private final InvertedIndexAlgorithm invertedIndex;
    private final TermStatisticsIndexAlgorithm statisticsIndex;
    private final DocumentRepository documentRepository;
    private final SearchStateManager stateManager;
    private final boolean autoSave;

    public IndexingCoordinator(
            TextAnalysisService textAnalysisService,
            BatchIndexingAlgorithm batchIndexingAlgorithm,
            InvertedIndexAlgorithm invertedIndex,
            TermStatisticsIndexAlgorithm statisticsIndex,
            DocumentRepository documentRepository,
            SearchStateManager stateManager,
            boolean autoSave
    ) {
        this.textAnalysisService = Objects.requireNonNull(
                textAnalysisService,
                "Text analysis service must not be null"
        );
        this.batchIndexingAlgorithm = Objects.requireNonNull(
                batchIndexingAlgorithm,
                "Batch indexing algorithm must not be null"
        );
        this.invertedIndex = Objects.requireNonNull(
                invertedIndex,
                "Inverted index must not be null"
        );
        this.statisticsIndex = Objects.requireNonNull(
                statisticsIndex,
                "Statistics index must not be null"
        );
        this.documentRepository = Objects.requireNonNull(
                documentRepository,
                "Document repository must not be null"
        );
        this.stateManager = Objects.requireNonNull(
                stateManager,
                "Search state manager must not be null"
        );
        this.autoSave = autoSave;
    }

    public BatchIndexingReport index(
            List<Document> documents,
            int parallelism
    ) {
        Objects.requireNonNull(
                documents,
                "Documents must not be null"
        );

        if (parallelism <= 0) {
            throw new IllegalArgumentException(
                    "Parallelism must be positive"
            );
        }

        long totalStartedAt = System.nanoTime();

        BatchAnalysisResult analyzedBatch =
                batchIndexingAlgorithm.buildSegments(
                        documents,
                        textAnalysisService,
                        parallelism
                );

        long mergeStartedAt = System.nanoTime();

        analyzedBatch.segments()
                .stream()
                .flatMap(segment ->
                        segment.documents().stream())
                .sorted(Comparator.comparingInt(
                        AnalyzedDocument::inputOrder
                ))
                .forEach(this::indexAnalyzedDocument);

        long mergeNanos =
                System.nanoTime() - mergeStartedAt;

        long saveNanos = 0L;

        if (autoSave && analyzedBatch.documentCount() > 0) {
            long saveStartedAt = System.nanoTime();
            stateManager.save();
            saveNanos = System.nanoTime() - saveStartedAt;
        }

        return new BatchIndexingReport(
                analyzedBatch.documentCount(),
                analyzedBatch.requestedParallelism(),
                analyzedBatch.workerCount(),
                analyzedBatch.segments().size(),
                analyzedBatch.analysisNanos(),
                mergeNanos,
                saveNanos,
                System.nanoTime() - totalStartedAt
        );
    }

    private void indexAnalyzedDocument(
            AnalyzedDocument analyzed
    ) {
        Document document = analyzed.document();
        List<String> terms = List.copyOf(
                analyzed.terms()
        );

        invertedIndex.putDocument(
                document.id(),
                terms
        );
        statisticsIndex.putDocument(
                document.id(),
                terms
        );
        documentRepository.put(document, terms);
    }
}
