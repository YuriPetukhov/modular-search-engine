package de.yuripetukhov.search.api.context;

import de.yuripetukhov.search.api.search.Document;

import java.util.Objects;

public record ContextSearchHit(
        Document document,
        String query,
        int startOffset,
        int endOffset,
        String leftContext,
        String match,
        String rightContext,
        String snippet
) {

    public ContextSearchHit {
        Objects.requireNonNull(document, "Document must not be null");
        Objects.requireNonNull(query, "Query must not be null");
        Objects.requireNonNull(leftContext, "Left context must not be null");
        Objects.requireNonNull(match, "Match must not be null");
        Objects.requireNonNull(rightContext, "Right context must not be null");
        Objects.requireNonNull(snippet, "Snippet must not be null");

        if (query.isBlank()) {
            throw new IllegalArgumentException("Query must not be blank");
        }

        if (startOffset < 0) {
            throw new IllegalArgumentException(
                    "Start offset must not be negative"
            );
        }

        if (endOffset < startOffset) {
            throw new IllegalArgumentException(
                    "End offset must be greater than or equal to start offset"
            );
        }

        if (endOffset > document.text().length()) {
            throw new IllegalArgumentException(
                    "End offset must not exceed document text length"
            );
        }

        query = query.trim();
    }
}
