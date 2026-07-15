package de.yuripetukhov.search.core.source;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocument;

import java.util.Objects;

public final class SourceDocumentNormalizer {

    public Document normalize(
            SourceDescriptor descriptor,
            SourceDocument sourceDocument
    ) {
        Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );
        Objects.requireNonNull(
                sourceDocument,
                "Source document must not be null"
        );

        if (!descriptor.sourceId().equals(
                sourceDocument.sourceId())) {
            throw new IllegalArgumentException(
                    "Source document belongs to a different source: "
                            + sourceDocument.sourceId()
                            + ", expected "
                            + descriptor.sourceId()
            );
        }

        String documentId = descriptor.sourceId()
                + ":"
                + sourceDocument.externalId();

        String searchableText = sourceDocument.title().isBlank()
                ? sourceDocument.content()
                : sourceDocument.title()
                        + "\n"
                        + sourceDocument.content();

        return new Document(
                documentId,
                searchableText,
                sourceDocument.title(),
                sourceDocument.uri()
        );
    }
}
