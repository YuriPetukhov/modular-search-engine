package de.yuripetukhov.search.api.pattern;

import de.yuripetukhov.search.api.search.Document;

import java.util.Objects;

public record MultiPatternSearchHit(
        Document document,
        String pattern,
        int startOffset,
        int endOffset,
        String snippet
) {

    public MultiPatternSearchHit {
        Objects.requireNonNull(document, "Document must not be null");
        Objects.requireNonNull(pattern, "Pattern must not be null");

        if (pattern.isBlank()) {
            throw new IllegalArgumentException("Pattern must not be blank");
        }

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

        pattern = pattern.trim();
        snippet = snippet == null ? "" : snippet.trim();
    }
}
