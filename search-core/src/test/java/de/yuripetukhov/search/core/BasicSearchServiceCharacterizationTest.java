package de.yuripetukhov.search.core;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.indexing.AnalyzedDocument;
import de.yuripetukhov.search.api.indexing.AnalyzedDocumentSegment;
import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.core.service.BasicSearchServiceFactory;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import de.yuripetukhov.search.spi.ranking.RankingStatistics;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.storage.SearchStateStore;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BasicSearchServiceCharacterizationTest {

    @Test
    void indexesAndSearchesThroughPublicContract() {
        SearchService service = newService(
                new InMemoryStateStore(),
                false,
                false
        );

        service.indexBatch(
                sampleDocuments(),
                2
        );

        SearchResponse andResponse = service.search(
                "java algorithms",
                SearchMode.AND
        );
        SearchResponse orResponse = service.search(
                "java algorithms",
                SearchMode.OR
        );

        assertEquals(
                List.of("d1"),
                documentIds(andResponse)
        );
        assertEquals(
                List.of("d1", "d2", "d3"),
                documentIds(orResponse)
        );
        assertEquals(
                List.of("d1", "d2", "d3"),
                service.documents()
                        .stream()
                        .map(Document::id)
                        .toList()
        );
    }

    @Test
    void reindexingSameIdReplacesTextAndOldTerms() {
        SearchService service = newService(
                new InMemoryStateStore(),
                false,
                false
        );

        service.index(new Document(
                "d1",
                "Java algorithms"
        ));
        service.index(new Document(
                "d1",
                "Streams and collections only"
        ));

        assertTrue(
                service.search("algorithms", SearchMode.AND)
                        .hits()
                        .isEmpty()
        );
        assertEquals(
                List.of("d1"),
                documentIds(service.search(
                        "streams collections",
                        SearchMode.AND
                ))
        );
        assertEquals(
                List.of(new Document(
                        "d1",
                        "Streams and collections only"
                )),
                service.documents()
        );
    }

    @Test
    void lastDuplicateInBatchWins() {
        SearchService service = newService(
                new InMemoryStateStore(),
                false,
                false
        );

        service.indexBatch(
                List.of(
                        new Document("d1", "Old java text"),
                        new Document("d2", "Algorithms"),
                        new Document("d1", "New streams text")
                ),
                3
        );

        assertTrue(
                service.search("java", SearchMode.AND)
                        .hits()
                        .isEmpty()
        );
        assertEquals(
                List.of("d1"),
                documentIds(service.search(
                        "streams",
                        SearchMode.AND
                ))
        );
        assertEquals(
                "New streams text",
                service.documents()
                        .stream()
                        .filter(document ->
                                document.id().equals("d1"))
                        .findFirst()
                        .orElseThrow()
                        .text()
        );
    }

    @Test
    void rankedSearchAppliesScoringAndTopKLimit() {
        SearchService service = newService(
                new InMemoryStateStore(),
                false,
                false
        );

        service.indexBatch(sampleDocuments(), 2);

        RankedSearchResponse response = service.searchTopK(
                "java algorithms",
                2
        );

        assertEquals(2, response.hitCount());
        assertEquals(
                List.of("d1", "d2"),
                response.hits()
                        .stream()
                        .map(hit -> hit.document().id())
                        .toList()
        );
        assertTrue(
                response.hits().get(0).score()
                        > response.hits().get(1).score()
        );
    }

    @Test
    void saveAndRestorePreserveDocumentsAndSearchBehavior() {
        InMemoryStateStore stateStore =
                new InMemoryStateStore();

        SearchService firstRuntime = newService(
                stateStore,
                false,
                false
        );
        List<Document> persistedDocuments = new ArrayList<>(
                sampleDocuments()
        );
        persistedDocuments.set(
                0,
                new Document(
                        "d1",
                        "Java Java algorithms and data structures",
                        "Java algorithms guide",
                        URI.create("https://docs.example.org/java")
                )
        );
        firstRuntime.indexBatch(persistedDocuments, 2);
        firstRuntime.save();

        SearchService restoredRuntime = newService(
                stateStore,
                true,
                false
        );

        assertEquals(3, restoredRuntime.documents().size());
        Document restoredDocument = restoredRuntime.documents()
                .stream()
                .filter(document -> document.id().equals("d1"))
                .findFirst()
                .orElseThrow();
        assertEquals("Java algorithms guide", restoredDocument.title());
        assertEquals(
                URI.create("https://docs.example.org/java"),
                restoredDocument.uri()
        );
        assertEquals(
                List.of("d1"),
                documentIds(restoredRuntime.search(
                        "java algorithms",
                        SearchMode.AND
                ))
        );
        assertEquals(
                "d1",
                restoredRuntime.searchTopK(
                                "java algorithms",
                                3
                        )
                        .hits()
                        .get(0)
                        .document()
                        .id()
        );
    }

    @Test
    void autoSaveRunsOnceForNonEmptyBatch() {
        InMemoryStateStore stateStore =
                new InMemoryStateStore();

        SearchService service = newService(
                stateStore,
                false,
                true
        );

        service.indexBatch(sampleDocuments(), 4);
        service.indexBatch(List.of(), 4);

        assertEquals(1, stateStore.saveCount());
        assertEquals(3, stateStore.snapshot().documentCount());
    }

    private SearchService newService(
            InMemoryStateStore stateStore,
            boolean loadOnStart,
            boolean autoSave
    ) {
        return new BasicSearchServiceFactory().create(
                new SimpleTextAnalysisService(),
                new SequentialBatchIndexingAlgorithm(),
                new InMemoryInvertedIndex(),
                new InMemoryStatisticsIndex(),
                new TermFrequencyRankingAlgorithm(),
                new FullSortTopKAlgorithm(),
                stateStore,
                loadOnStart,
                autoSave
        );
    }

    private List<Document> sampleDocuments() {
        return List.of(
                new Document(
                        "d1",
                        "Java Java algorithms and data structures"
                ),
                new Document(
                        "d2",
                        "Java collections and streams"
                ),
                new Document(
                        "d3",
                        "Search algorithms use inverted indexes"
                )
        );
    }

    private List<String> documentIds(
            SearchResponse response
    ) {
        return response.hits()
                .stream()
                .map(hit -> hit.document().id())
                .toList();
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
                TextAnalysisService textAnalysisService,
                int parallelism
        ) {
            if (documents.isEmpty()) {
                return BatchAnalysisResult.empty(parallelism);
            }

            List<AnalyzedDocument> analyzedDocuments =
                    new ArrayList<>();

            for (int index = 0;
                 index < documents.size();
                 index++) {

                Document document = documents.get(index);

                analyzedDocuments.add(
                        new AnalyzedDocument(
                                index,
                                document,
                                textAnalysisService
                                        .analyze(document.text())
                                        .tokens()
                        )
                );
            }

            return new BatchAnalysisResult(
                    List.of(new AnalyzedDocumentSegment(
                            0,
                            analyzedDocuments
                    )),
                    parallelism,
                    1,
                    1L
            );
        }
    }

    private static final class InMemoryInvertedIndex
            implements InvertedIndexAlgorithm {

        private final Map<String, List<String>> termsByDocument =
                new LinkedHashMap<>();

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {
            termsByDocument.put(
                    documentId,
                    List.copyOf(terms)
            );
        }

        @Override
        public List<String> search(
                List<String> terms,
                SearchMode mode
        ) {
            Set<String> queryTerms =
                    new LinkedHashSet<>(terms);

            return termsByDocument.entrySet()
                    .stream()
                    .filter(entry -> matches(
                            new HashSet<>(entry.getValue()),
                            queryTerms,
                            mode
                    ))
                    .map(Map.Entry::getKey)
                    .toList();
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
            return termsByDocument.size();
        }

        private boolean matches(
                Set<String> documentTerms,
                Set<String> queryTerms,
                SearchMode mode
        ) {
            if (queryTerms.isEmpty()) {
                return false;
            }

            return switch (mode) {
                case AND -> documentTerms.containsAll(
                        queryTerms
                );
                case OR -> queryTerms.stream()
                        .anyMatch(documentTerms::contains);
            };
        }
    }

    private static final class InMemoryStatisticsIndex
            implements TermStatisticsIndexAlgorithm {

        private final Map<String, List<String>> termsByDocument =
                new LinkedHashMap<>();

        @Override
        public void putDocument(
                String documentId,
                List<String> terms
        ) {
            termsByDocument.put(
                    documentId,
                    List.copyOf(terms)
            );
        }

        @Override
        public List<String> candidateDocumentIds(
                List<String> terms
        ) {
            Set<String> queryTerms = new HashSet<>(terms);

            return termsByDocument.entrySet()
                    .stream()
                    .filter(entry -> entry.getValue()
                            .stream()
                            .anyMatch(queryTerms::contains))
                    .map(Map.Entry::getKey)
                    .toList();
        }

        @Override
        public int documentCount() {
            return termsByDocument.size();
        }

        @Override
        public double averageDocumentLength() {
            return termsByDocument.values()
                    .stream()
                    .mapToInt(List::size)
                    .average()
                    .orElse(0.0);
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
            return (int) termsByDocument
                    .getOrDefault(documentId, List.of())
                    .stream()
                    .filter(term::equals)
                    .count();
        }

        @Override
        public int documentFrequency(String term) {
            return (int) termsByDocument.values()
                    .stream()
                    .filter(terms -> terms.contains(term))
                    .count();
        }
    }

    private static final class TermFrequencyRankingAlgorithm
            implements RankingAlgorithm {

        @Override
        public double score(
                String documentId,
                List<String> queryTerms,
                RankingStatistics statistics
        ) {
            return queryTerms.stream()
                    .distinct()
                    .mapToInt(term ->
                            statistics.termFrequency(
                                    term,
                                    documentId
                            ))
                    .sum();
        }
    }

    private static final class FullSortTopKAlgorithm
            implements TopKAlgorithm {

        @Override
        public List<ScoredDocument> select(
                List<ScoredDocument> candidates,
                int limit
        ) {
            return candidates.stream()
                    .sorted(ScoredDocument.BEST_FIRST)
                    .limit(limit)
                    .toList();
        }
    }

    private static final class InMemoryStateStore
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
            return "memory://characterization-test";
        }

        SearchStateSnapshot snapshot() {
            return snapshot;
        }

        int saveCount() {
            return saveCount;
        }
    }
}
