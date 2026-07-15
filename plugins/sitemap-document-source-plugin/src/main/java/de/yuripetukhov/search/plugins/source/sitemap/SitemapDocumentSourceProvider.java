package de.yuripetukhov.search.plugins.source.sitemap;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.DocumentSourceProvider;

import java.util.Objects;

public final class SitemapDocumentSourceProvider
        implements DocumentSourceProvider {

    public static final String TYPE_ID = "sitemap";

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
                    "Sitemap provider cannot create source type: "
                            + descriptor.typeId()
            );
        }

        SitemapSourceSettings settings =
                SitemapSourceSettings.from(descriptor);

        return new SitemapDocumentSource(
                descriptor,
                settings
        );
    }
}
