package de.yuripetukhov.search.plugins.source.sitemap;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceScanRequest;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.SourceScan;

import java.net.http.HttpClient;
import java.util.Objects;

final class SitemapDocumentSource implements DocumentSource {

    private final SourceDescriptor descriptor;
    private final SitemapSourceSettings settings;
    private final HttpClient httpClient;

    SitemapDocumentSource(
            SourceDescriptor descriptor,
            SitemapSourceSettings settings
    ) {
        this.descriptor = Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );
        this.settings = Objects.requireNonNull(
                settings,
                "Sitemap source settings must not be null"
        );
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(settings.requestTimeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public SourceDescriptor descriptor() {
        return descriptor;
    }

    @Override
    public SourceScan openScan(
            SourceScanRequest request
    ) {
        Objects.requireNonNull(
                request,
                "Source scan request must not be null"
        );

        return new SitemapSourceScan(
                descriptor,
                settings,
                httpClient
        );
    }
}
