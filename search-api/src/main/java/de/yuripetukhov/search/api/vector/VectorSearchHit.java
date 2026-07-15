package de.yuripetukhov.search.api.vector;

import de.yuripetukhov.search.api.search.Document;

import java.util.Objects;


public record VectorSearchHit(
        Document document,
        double score,
        String explanation
) {

    public VectorSearchHit {
        Objects.requireNonNull(document, "Document must not be null");
        if (Double.isNaN(score) || Double.isInfinite(score)) {
            throw new IllegalArgumentException(
                    "Vector search score must be finite"
            );
        }
        explanation = explanation == null ? "" : explanation.trim();
    }
}
