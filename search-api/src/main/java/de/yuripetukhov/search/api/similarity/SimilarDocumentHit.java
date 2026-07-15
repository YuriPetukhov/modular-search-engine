package de.yuripetukhov.search.api.similarity;

import de.yuripetukhov.search.api.search.Document;

import java.util.Objects;

public record SimilarDocumentHit(
        Document firstDocument,
        Document secondDocument,
        double score,
        String metric
) {

    public SimilarDocumentHit {
        Objects.requireNonNull(firstDocument, "First document must not be null");
        Objects.requireNonNull(secondDocument, "Second document must not be null");
        Objects.requireNonNull(metric, "Similarity metric must not be null");

        if (firstDocument.id().equals(secondDocument.id())) {
            throw new IllegalArgumentException(
                    "Similar document pair must contain two different documents"
            );
        }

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
