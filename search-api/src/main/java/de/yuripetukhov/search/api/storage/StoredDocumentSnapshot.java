package de.yuripetukhov.search.api.storage;

import java.util.List;

public record StoredDocumentSnapshot(
        String documentId,
        String text,
        String title,
        String uri,
        List<String> terms
) {

    public StoredDocumentSnapshot(
            String documentId,
            String text,
            List<String> terms
    ) {
        this(documentId, text, "", "", terms);
    }

    public StoredDocumentSnapshot {
        if (documentId == null || documentId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID must not be blank"
            );
        }

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Document text must not be blank"
            );
        }

        if (terms == null) {
            throw new IllegalArgumentException(
                    "Document terms must not be null"
            );
        }

        documentId = documentId.trim();
        text = text.trim();
        title = title == null ? "" : title.trim();
        uri = uri == null ? "" : uri.trim();
        terms = terms.stream()
                .map(term -> {
                    if (term == null || term.isBlank()) {
                        throw new IllegalArgumentException(
                                "Document term must not be blank"
                        );
                    }

                    return term.trim();
                })
                .toList();
    }
}
