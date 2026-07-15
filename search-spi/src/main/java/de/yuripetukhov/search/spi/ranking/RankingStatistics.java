package de.yuripetukhov.search.spi.ranking;

public interface RankingStatistics {

    int documentCount();

    double averageDocumentLength();

    int documentLength(String documentId);

    int termFrequency(String term, String documentId);

    int documentFrequency(String term);
}
