package de.yuripetukhov.search.api.source;

import java.util.Objects;

public record SourceDocumentItem(
        SourceDocument document
) implements SourceScanItem {

    public SourceDocumentItem {
        Objects.requireNonNull(
                document,
                "Source document must not be null"
        );
    }
}
