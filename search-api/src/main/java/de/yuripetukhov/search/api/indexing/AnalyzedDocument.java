package de.yuripetukhov.search.api.indexing;

import de.yuripetukhov.search.api.search.Document;

import java.util.List;
import java.util.Objects;

public record AnalyzedDocument(
        int inputOrder,
        Document document,
        List<String> terms
) {

    public AnalyzedDocument {
        if (inputOrder < 0) {
            throw new IllegalArgumentException(
                    "Input order must not be negative"
            );
        }

        Objects.requireNonNull(
                document,
                "Analyzed document must not be null"
        );
        Objects.requireNonNull(
                terms,
                "Analyzed document terms must not be null"
        );

        terms = terms.stream()
                .map(term -> {
                    if (term == null || term.isBlank()) {
                        throw new IllegalArgumentException(
                                "Analyzed document term must not be blank"
                        );
                    }

                    return term.trim();
                })
                .toList();
    }
}
