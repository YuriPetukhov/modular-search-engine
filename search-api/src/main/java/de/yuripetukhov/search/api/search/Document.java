package de.yuripetukhov.search.api.search;

import java.net.URI;

public record Document(
        String id,
        String text,
        String title,
        URI uri
) {

    public Document(String id, String text) {
        this(id, text, "", null);
    }

    public Document {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Document ID must not be blank"
            );
        }

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Document text must not be blank"
            );
        }

        id = id.trim();
        text = text.trim();
        title = title == null ? "" : title.trim();
    }
}
