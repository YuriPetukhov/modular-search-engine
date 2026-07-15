package de.yuripetukhov.search.plugins.ranking.bm25;

import de.yuripetukhov.search.spi.ranking.RankingStatistics;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Bm25RankingAlgorithmTest {

    @Test
    void higherTermFrequencyProducesHigherScore() {
        Bm25RankingAlgorithm algorithm = new Bm25RankingAlgorithm();
        RankingStatistics statistics = new TestStatistics();

        double frequent = algorithm.score(
                "frequent",
                List.of("java"),
                statistics
        );
        double rare = algorithm.score(
                "rare",
                List.of("java"),
                statistics
        );

        assertTrue(frequent > rare);
    }

    @Test
    void returnsZeroWhenCorpusIsEmpty() {
        Bm25RankingAlgorithm algorithm = new Bm25RankingAlgorithm();

        assertEquals(
                0.0,
                algorithm.score(
                        "d1",
                        List.of("java"),
                        new EmptyStatistics()
                )
        );
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Bm25RankingAlgorithm(-1.0, 0.75)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> new Bm25RankingAlgorithm(1.2, 1.5)
        );
    }

    private static final class EmptyStatistics
            implements RankingStatistics {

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
        public int termFrequency(String term, String documentId) {
            return 0;
        }

        @Override
        public int documentFrequency(String term) {
            return 0;
        }
    }

    private static final class TestStatistics
            implements RankingStatistics {

        @Override
        public int documentCount() {
            return 10;
        }

        @Override
        public double averageDocumentLength() {
            return 10.0;
        }

        @Override
        public int documentLength(String documentId) {
            return 10;
        }

        @Override
        public int termFrequency(String term, String documentId) {
            return documentId.equals("frequent") ? 4 : 1;
        }

        @Override
        public int documentFrequency(String term) {
            return 2;
        }
    }
}
