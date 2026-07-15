package de.yuripetukhov.search.api.search;

import java.util.Objects;

public record SearchHit(
        Document document
) {

    public SearchHit {
        Objects.requireNonNull(
                document,
                "Search hit document must not be null"
        );
    }
}
