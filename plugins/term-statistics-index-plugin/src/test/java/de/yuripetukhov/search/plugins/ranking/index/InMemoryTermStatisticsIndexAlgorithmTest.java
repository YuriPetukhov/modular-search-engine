package de.yuripetukhov.search.plugins.ranking.index;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryTermStatisticsIndexAlgorithmTest {

    @Test
    void storesFrequenciesLengthsAndCandidates() {
        InMemoryTermStatisticsIndexAlgorithm index =
                new InMemoryTermStatisticsIndexAlgorithm();

        index.putDocument("d1", List.of("java", "java", "search"));
        index.putDocument("d2", List.of("java", "algorithms"));

        assertEquals(2, index.documentCount());
        assertEquals(2.5, index.averageDocumentLength());
        assertEquals(3, index.documentLength("d1"));
        assertEquals(2, index.termFrequency("java", "d1"));
        assertEquals(2, index.documentFrequency("java"));
        assertEquals(List.of("d1", "d2"),
                index.candidateDocumentIds(List.of("java")));
    }

    @Test
    void reindexReplacesOldStatistics() {
        InMemoryTermStatisticsIndexAlgorithm index =
                new InMemoryTermStatisticsIndexAlgorithm();

        index.putDocument("d1", List.of("java", "java", "search"));
        index.putDocument("d1", List.of("streams"));

        assertEquals(1, index.documentCount());
        assertEquals(1.0, index.averageDocumentLength());
        assertEquals(0, index.documentFrequency("java"));
        assertEquals(1, index.documentFrequency("streams"));
        assertEquals(List.of(),
                index.candidateDocumentIds(List.of("java")));
    }
}
