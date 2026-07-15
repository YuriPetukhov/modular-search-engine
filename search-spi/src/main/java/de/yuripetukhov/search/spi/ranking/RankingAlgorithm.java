package de.yuripetukhov.search.spi.ranking;

import java.util.List;

public interface RankingAlgorithm {

    double score(
            String documentId,
            List<String> queryTerms,
            RankingStatistics statistics
    );
}
