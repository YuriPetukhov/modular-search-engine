package de.yuripetukhov.search.core;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.AnalyzedDocumentSegment;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.core.document.InMemoryDocumentRepository;
import de.yuripetukhov.search.core.indexing.IndexingCoordinator;
import de.yuripetukhov.search.core.persistence.SearchStateManager;
import de.yuripetukhov.search.core.query.BooleanSearchExecutor;
import de.yuripetukhov.search.core.query.RankedSearchExecutor;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;
import de.yuripetukhov.search.spi.storage.SearchStateStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreComponentRefactorTest {

    @Test
    void repositoryReplacesDocumentAndCreatesDefensiveSnapshot() {
        InMemoryDocumentRepository repository =
                new InMemoryDocumentRepository();

        repository.put(
                new Document("d1", "Old text"),
                List.of("old")
        );
        repository.put(
                new Document("d1", "New text"),
                List.of("new", "text")
        );

        assertEquals(
                List.of(new Document("d1", "New text")),
                repository.findAll()
        );
        assertEquals(
                List.of("new", "text"),
                repository.snapshot()
                        .documents()
                        .get(0)
                        .terms()
        );
    }

    @Test
    void queryExecutorsMapAlgorithmResultsToStoredDocuments() {
        InMemoryDocumentRepository repository =
                new InMemoryDocumentRepository();
        repository.put(
                new Document("d1", "Java algorithms"),
                List.of("java", "algorithms")
        );
        repository.put(
                new Document("d2", "Java streams"),
                List.of("java", "streams")
        );

        RecordingInvertedIndex invertedIndex =
                new RecordingInvertedIndex();
        invertedIndex.searchResult =
                List.of("d2", "missing", "d1");

        BooleanSearchExecutor booleanExecutor =
                new BooleanSearchExecutor(
                        new SimpleAnalysisService(),
                        invertedIndex,
                        repository
                );

        assertEquals(
                List.of("d2", "d1"),
                booleanExecutor
                        .search("JAVA algorithms", SearchMode.OR)
                        .hits()
                        .stream()
                        .map(hit -> hit.document().id())
                        .toList()
        );

        RecordingStatisticsIndex statisticsIndex =
                new RecordingStatisticsIndex();
        statisticsIndex.candidates = List.of("d1", "d2");

        RankingAlgorithm ranking = (
                documentId,
                queryTerms,
                statistics
        ) -> documentId.equals("d2") ? 2.0 : 1.0;

        TopKAlgorithm topK = (candidates, limit) ->
                candidates.stream()
                        .sorted(ScoredDocument.BEST_FIRST)
                        .limit(limit)
                        .toList();

        RankedSearchExecutor rankedExecutor =
                new RankedSearchExecutor(
                        new SimpleAnalysisService(),
                        statisticsIndex,
                        ranking,
                        topK,
                        repository
                );

        assertEquals(
                List.of("d2", "d1"),
                rankedExecutor
                        .search("java", 2)
                        .hits()
                        .stream()
                        .map(hit -> hit.document().id())
                        .toList()
        );
    }

    @Test
    void indexingCoordinatorMergesByInputOrderAndSavesOnce() {
        InMemoryDocumentRepository repository =
                new InMemoryDocumentRepository();
        RecordingInvertedIndex invertedIndex =
                new RecordingInvertedIndex();
        RecordingStatisticsIndex statisticsIndex =
                new RecordingStatisticsIndex();
        RecordingStateStore stateStore =
                new RecordingStateStore();
        SearchStateManager stateManager =
                new SearchStateManager(
                        stateStore,
                        repository,
                        invertedIndex,
                        statisticsIndex
                );

        BatchIndexingAlgorithm batchAlgorithm = (
                documents,
                analysis,
                parallelism
        ) -> new BatchAnalysisResult(
                List.of(
                        new AnalyzedDocumentSegment(
                                0,
                                List.of(new AnalyzedDocument(
                                        2,
                                        documents.get(2),
                                        List.of("new")
                                ))
                        ),
                        new AnalyzedDocumentSegment(
                                1,
                                List.of(
                                        new AnalyzedDocument(
                                                0,
                                                documents.get(0),
                                                List.of("old")
                                        ),
                                        new AnalyzedDocument(
                                                1,
                                                documents.get(1),
                                                List.of("middle")
                                        )
                                )
                        )
                ),
                parallelism,
                2,
                10L
        );

        IndexingCoordinator coordinator =
                new IndexingCoordinator(
                        new SimpleAnalysisService(),
                        batchAlgorithm,
                        invertedIndex,
                        statisticsIndex,
                        repository,
                        stateManager,
                        true
                );

        coordinator.index(
                List.of(
                        new Document("d1", "Old"),
                        new Document("d2", "Middle"),
                        new Document("d1", "New")
                ),
                2
        );

        assertEquals(
                "New",
                repository.findById("d1")
                        .orElseThrow()
                        .text()
        );
        assertEquals(
                List.of("new"),
                invertedIndex.termsByDocument.get("d1")
        );
        assertEquals(1, stateStore.saveCount);
        assertEquals(2, stateStore.snapshot.documentCount());
    }

    @Test
    void stateManagerRestoresRepositoryAndBothIndexes() {
        RecordingStateStore stateStore =
                new RecordingStateStore();
        InMemoryDocumentRepository sourceRepository =
                new InMemoryDocumentRepository();
        sourceRepository.put(
                new Document("d1", "Java algorithms"),
                List.of("java", "algorithms")
        );
        stateStore.snapshot = sourceRepository.snapshot();

        InMemoryDocumentRepository restoredRepository =
                new InMemoryDocumentRepository();
        RecordingInvertedIndex invertedIndex =
                new RecordingInvertedIndex();
        RecordingStatisticsIndex statisticsIndex =
                new RecordingStatisticsIndex();

        SearchStateManager manager =
                new SearchStateManager(
                        stateStore,
                        restoredRepository,
                        invertedIndex,
                        statisticsIndex
                );

        manager.restoreFromStore();

        assertTrue(restoredRepository.findById("d1").isPresent());
        assertEquals(
                List.of("java", "algorithms"),
                invertedIndex.termsByDocument.get("d1")
        );
        assertEquals(
                List.of("java", "algorithms"),
                statisticsIndex.termsByDocument.get("d1")
        );
    }

    private static final class SimpleAnalysisService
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

    private static final class RecordingInvertedIndex
            implements InvertedIndexAlgorithm {

        private final Map<String, List<String>> termsByDocument =
                new LinkedHashMap<>();
        private List<String> searchResult = List.of();

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {
            termsByDocument.put(documentId, List.copyOf(terms));
        }

        @Override
        public List<String> search(
                List<String> terms,
                SearchMode mode
        ) {
            return searchResult;
        }

        @Override
        public long countMatches(
                List<String> terms,
                SearchMode mode
        ) {
            return searchResult.size();
        }

        @Override
        public int documentCount() {
            return termsByDocument.size();
        }
    }

    private static final class RecordingStatisticsIndex
            implements TermStatisticsIndexAlgorithm {

        private final Map<String, List<String>> termsByDocument =
                new LinkedHashMap<>();
        private List<String> candidates = List.of();

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {
            termsByDocument.put(documentId, List.copyOf(terms));
        }

        @Override
        public List<String> candidateDocumentIds(
                List<String> terms
        ) {
            return candidates;
        }

        @Override
        public int documentCount() {
            return termsByDocument.size();
        }

        @Override
        public double averageDocumentLength() {
            return 0.0;
        }

        @Override
        public int documentLength(String documentId) {
            return termsByDocument
                    .getOrDefault(documentId, List.of())
                    .size();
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

    private static final class RecordingStateStore
            implements SearchStateStore {

        private SearchStateSnapshot snapshot =
                SearchStateSnapshot.empty();
        private int saveCount;

        @Override
        public SearchStateSnapshot load() {
            return snapshot;
        }

        @Override
        public void save(SearchStateSnapshot snapshot) {
            this.snapshot = snapshot;
            saveCount++;
        }

        @Override
        public String location() {
            return "memory://test";
        }
    }
}
