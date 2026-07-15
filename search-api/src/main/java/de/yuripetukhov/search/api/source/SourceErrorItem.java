package de.yuripetukhov.search.api.source;

import java.util.Objects;

public record SourceErrorItem(
        SourceScanError error
) implements SourceScanItem {

    public SourceErrorItem {
        Objects.requireNonNull(
                error,
                "Source scan error must not be null"
        );
    }
}
