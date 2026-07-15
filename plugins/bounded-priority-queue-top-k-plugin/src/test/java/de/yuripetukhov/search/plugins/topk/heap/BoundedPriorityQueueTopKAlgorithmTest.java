package de.yuripetukhov.search.plugins.topk.heap;

import de.yuripetukhov.search.api.ranking.ScoredDocument;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoundedPriorityQueueTopKAlgorithmTest {

    @Test
    void returnsBestCandidatesWithDeterministicTieBreak() {
        BoundedPriorityQueueTopKAlgorithm algorithm =
                new BoundedPriorityQueueTopKAlgorithm();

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
}
