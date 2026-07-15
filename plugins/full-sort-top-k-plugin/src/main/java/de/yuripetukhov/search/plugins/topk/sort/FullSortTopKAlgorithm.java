package de.yuripetukhov.search.plugins.topk.sort;

import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;

import java.util.List;
import java.util.Objects;

public final class FullSortTopKAlgorithm implements TopKAlgorithm {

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

        return candidates.stream()
                .sorted(ScoredDocument.BEST_FIRST)
                .limit(limit)
                .toList();
    }
}
