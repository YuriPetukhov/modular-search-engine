package de.yuripetukhov.search.api.indexing;

import java.util.List;
import java.util.Objects;

public record AnalyzedDocumentSegment(
        int segmentNumber,
        List<AnalyzedDocument> documents
) {

    public AnalyzedDocumentSegment {
        if (segmentNumber < 0) {
            throw new IllegalArgumentException(
                    "Segment number must not be negative"
            );
        }

        Objects.requireNonNull(
                documents,
                "Segment documents must not be null"
        );

        documents = List.copyOf(documents);
    }

    public int documentCount() {
        return documents.size();
    }
}
