package de.yuripetukhov.search.spi.ranking;

import de.yuripetukhov.search.api.ranking.ScoredDocument;

import java.util.List;

public interface TopKAlgorithm {

    List<ScoredDocument> select(
            List<ScoredDocument> candidates,
            int limit
    );
}
