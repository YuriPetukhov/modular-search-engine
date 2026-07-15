package de.yuripetukhov.search.api.search;

import java.util.Objects;

public record RankedSearchHit(
        Document document,
        double score
) {

    public RankedSearchHit {
        Objects.requireNonNull(
                document,
                "Ranked search hit document must not be null"
        );

        if (!Double.isFinite(score) || score < 0.0) {
            throw new IllegalArgumentException(
                    "Score must be a finite non-negative number"
            );
        }
    }
}
