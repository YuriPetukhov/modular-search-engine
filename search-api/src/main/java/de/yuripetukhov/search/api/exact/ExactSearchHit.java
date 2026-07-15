package de.yuripetukhov.search.api.exact;

import de.yuripetukhov.search.api.search.Document;

import java.util.Objects;

public record ExactSearchHit(
        Document document,
        int startOffset,
        int endOffset,
        String snippet
) {

    public ExactSearchHit {
        Objects.requireNonNull(document, "Document must not be null");

        if (startOffset < 0) {
            throw new IllegalArgumentException(
                    "Start offset must not be negative"
            );
        }

        if (endOffset <= startOffset) {
            throw new IllegalArgumentException(
                    "End offset must be greater than start offset"
            );
        }

        if (endOffset > document.text().length()) {
            throw new IllegalArgumentException(
                    "End offset must not exceed document text length"
            );
        }

        snippet = snippet == null ? "" : snippet.trim();
    }
}
