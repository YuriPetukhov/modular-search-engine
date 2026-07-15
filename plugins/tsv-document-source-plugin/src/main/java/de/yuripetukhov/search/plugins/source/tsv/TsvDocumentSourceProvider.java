package de.yuripetukhov.search.plugins.source.tsv;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;

import java.util.Objects;

public final class TsvDocumentSourceProvider
        implements DocumentSourceProvider {

    public static final String TYPE_ID = "tsv";

    @Override
    public String typeId() {
        return TYPE_ID;
    }

    @Override
    public DocumentSource create(
            SourceDescriptor descriptor
    ) {
        Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );

        if (!TYPE_ID.equals(descriptor.typeId())) {
            throw new IllegalArgumentException(
                    "TSV provider cannot create source type: "
                            + descriptor.typeId()
            );
        }

        return new TsvDocumentSource(
                descriptor,
                TsvSourceSettings.from(descriptor)
        );
    }
}
