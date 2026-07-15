package de.yuripetukhov.search.plugins.ranking.bm25;

import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import de.yuripetukhov.search.spi.ranking.RankingStatistics;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

public final class Bm25RankingAlgorithm implements RankingAlgorithm {

    public static final double DEFAULT_K1 = 1.2;
    public static final double DEFAULT_B = 0.75;

    private final double k1;
    private final double b;

    public Bm25RankingAlgorithm() {
        this(DEFAULT_K1, DEFAULT_B);
    }

    public Bm25RankingAlgorithm(double k1, double b) {
        if (!Double.isFinite(k1) || k1 <= 0.0) {
            throw new IllegalArgumentException(
                    "BM25 k1 must be a positive finite number"
            );
        }

        if (!Double.isFinite(b) || b < 0.0 || b > 1.0) {
            throw new IllegalArgumentException(
                    "BM25 b must be between 0 and 1"
            );
        }

        this.k1 = k1;
        this.b = b;
    }

    @Override
    public double score(
            String documentId,
            List<String> queryTerms,
            RankingStatistics statistics
    ) {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID must not be blank"
            );
        }

        Objects.requireNonNull(queryTerms, "Query terms must not be null");
        Objects.requireNonNull(statistics, "Statistics must not be null");

        int documentCount = statistics.documentCount();
        double averageLength = statistics.averageDocumentLength();

        if (documentCount == 0 || averageLength <= 0.0) {
            return 0.0;
        }

        int documentLength = statistics.documentLength(documentId);
        double score = 0.0;

        for (String term : new LinkedHashSet<>(queryTerms)) {
            int termFrequency = statistics.termFrequency(
                    term,
                    documentId
            );

            if (termFrequency == 0) {
                continue;
            }

            int documentFrequency = statistics.documentFrequency(term);
            double idf = Math.log(
                    1.0
                            + (documentCount - documentFrequency + 0.5)
                            / (documentFrequency + 0.5)
            );

            double normalization = k1 * (
                    1.0 - b
                            + b * documentLength / averageLength
            );

            score += idf
                    * termFrequency
                    * (k1 + 1.0)
                    / (termFrequency + normalization);
        }

        return score;
    }

    public double k1() {
        return k1;
    }

    public double b() {
        return b;
    }
}
