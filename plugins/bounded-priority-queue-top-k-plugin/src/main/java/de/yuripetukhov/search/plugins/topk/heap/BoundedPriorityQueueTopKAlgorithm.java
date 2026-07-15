package de.yuripetukhov.search.plugins.topk.heap;

import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;

import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

public final class BoundedPriorityQueueTopKAlgorithm
        implements TopKAlgorithm {

    @Override
    public List<ScoredDocument> select(
            List<ScoredDocument> candidates,
            int limit
    ) {
        Objects.requireNonNull(candidates, "Candidates must not be null");

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Top-k limit must be positive"
            );
        }

        PriorityQueue<ScoredDocument> heap =
                new PriorityQueue<>(limit, ScoredDocument.WORST_FIRST);

        for (ScoredDocument candidate : candidates) {
            Objects.requireNonNull(
                    candidate,
                    "Candidate must not be null"
            );

            if (heap.size() < limit) {
                heap.add(candidate);
                continue;
            }

            ScoredDocument worstSelected = heap.peek();

            if (ScoredDocument.BEST_FIRST.compare(
                    candidate,
                    worstSelected
            ) < 0) {
                heap.poll();
                heap.add(candidate);
            }
        }

        return heap.stream()
                .sorted(ScoredDocument.BEST_FIRST)
                .toList();
    }
}
