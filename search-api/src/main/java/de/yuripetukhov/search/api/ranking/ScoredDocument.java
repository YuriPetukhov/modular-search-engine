package de.yuripetukhov.search.api.ranking;

import java.util.Comparator;

public record ScoredDocument(
        String documentId,
        double score
) {

    public static final Comparator<ScoredDocument> BEST_FIRST =
            Comparator.comparingDouble(ScoredDocument::score)
                    .reversed()
                    .thenComparing(ScoredDocument::documentId);

    public static final Comparator<ScoredDocument> WORST_FIRST =
            Comparator.comparingDouble(ScoredDocument::score)
                    .thenComparing(
                            ScoredDocument::documentId,
                            Comparator.reverseOrder()
                    );

    public ScoredDocument {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID must not be blank"
            );
        }

        if (!Double.isFinite(score) || score < 0.0) {
            throw new IllegalArgumentException(
                    "Score must be a finite non-negative number"
            );
        }

        documentId = documentId.trim();
    }
}
