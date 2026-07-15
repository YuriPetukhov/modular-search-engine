package de.yuripetukhov.search.spi.ranking;

import java.util.List;

public interface TermStatisticsIndexAlgorithm
        extends RankingStatistics {

    void putDocument(String documentId, List<String> terms);

    List<String> candidateDocumentIds(List<String> terms);
}
