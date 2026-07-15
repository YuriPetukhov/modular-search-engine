package de.yuripetukhov.search.api.similarity;

import java.util.Objects;

public record DocumentSimilarityScore(
        double score,
        String metric
) {

    public DocumentSimilarityScore {
        Objects.requireNonNull(metric, "Similarity metric must not be null");

        if (Double.isNaN(score) || Double.isInfinite(score)) {
            throw new IllegalArgumentException(
                    "Similarity score must be a finite number"
            );
        }

        if (score < 0.0 || score > 1.0) {
            throw new IllegalArgumentException(
                    "Similarity score must be from 0.0 to 1.0"
            );
        }

        if (metric.isBlank()) {
            throw new IllegalArgumentException(
                    "Similarity metric must not be blank"
            );
        }

        metric = metric.trim();
    }
}
