package de.yuripetukhov.search.api.search;

import java.util.Locale;

public enum SearchMode {
    AND,
    OR;

    public static SearchMode parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Search mode must be AND or OR"
            );
        }

        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Unknown search mode: " + value
                            + ". Expected AND or OR",
                    exception
            );
        }
    }
}
