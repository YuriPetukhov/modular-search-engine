package de.yuripetukhov.search.plugins.topk.sort;

import de.yuripetukhov.search.api.ranking.ScoredDocument;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FullSortTopKAlgorithmTest {

    @Test
    void returnsBestCandidatesWithDeterministicTieBreak() {
        FullSortTopKAlgorithm algorithm = new FullSortTopKAlgorithm();

        List<ScoredDocument> result = algorithm.select(
                List.of(
                        new ScoredDocument("d3", 2.0),
                        new ScoredDocument("d2", 3.0),
                        new ScoredDocument("d1", 3.0),
                        new ScoredDocument("d4", 1.0)
                ),
                2
        );

        assertEquals(
                List.of(
                        new ScoredDocument("d1", 3.0),
                        new ScoredDocument("d2", 3.0)
                ),
                result
        );
    }

    @Test
    void rejectsNonPositiveLimit() {
        FullSortTopKAlgorithm algorithm = new FullSortTopKAlgorithm();

        assertThrows(
                IllegalArgumentException.class,
                () -> algorithm.select(List.of(), 0)
        );
    }
}
