package de.yuripetukhov.search.plugins.source.tsv;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceScanRequest;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.SourceScan;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.Objects;

final class TsvDocumentSource implements DocumentSource {

    private final SourceDescriptor descriptor;
    private final TsvSourceSettings settings;

    TsvDocumentSource(
            SourceDescriptor descriptor,
            TsvSourceSettings settings
    ) {
        this.descriptor = Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );
        this.settings = Objects.requireNonNull(
                settings,
                "TSV source settings must not be null"
        );
    }

    @Override
    public SourceDescriptor descriptor() {
        return descriptor;
    }

    @Override
    public SourceScan openScan(SourceScanRequest request) {
        Objects.requireNonNull(
                request,
                "Source scan request must not be null"
        );

        if (!Files.isRegularFile(settings.path())) {
            throw new IllegalArgumentException(
                    "TSV source file does not exist: "
                            + settings.path()
            );
        }

        try {
            BufferedReader reader = Files.newBufferedReader(
                    settings.path(),
                    settings.charset()
            );
            FileTime modifiedAt = Files.getLastModifiedTime(
                    settings.path()
            );
            long size = Files.size(settings.path());
            String version = modifiedAt.toMillis()
                    + ":"
                    + size;

            return new TsvSourceScan(
                    descriptor,
                    settings,
                    reader,
                    modifiedAt.toInstant(),
                    version
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to open TSV source: "
                            + settings.path(),
                    exception
            );
        }
    }
}
