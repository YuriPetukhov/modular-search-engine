package de.yuripetukhov.search.plugins.source.tsv;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocument;
import de.yuripetukhov.search.api.source.SourceDocumentItem;
import de.yuripetukhov.search.api.source.SourceErrorItem;
import de.yuripetukhov.search.api.source.SourceScanError;
import de.yuripetukhov.search.api.source.SourceScanItem;
import de.yuripetukhov.search.spi.source.SourceScan;

import java.io.BufferedReader;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

final class TsvSourceScan implements SourceScan {

    private final SourceDescriptor descriptor;
    private final TsvSourceSettings settings;
    private final BufferedReader reader;
    private final Instant modifiedAt;
    private final String version;

    private SourceScanItem nextItem;
    private long lineNumber;
    private boolean finished;
    private boolean closed;

    TsvSourceScan(
            SourceDescriptor descriptor,
            TsvSourceSettings settings,
            BufferedReader reader,
            Instant modifiedAt,
            String version
    ) {
        this.descriptor = Objects.requireNonNull(
                descriptor,
                "Source descriptor must not be null"
        );
        this.settings = Objects.requireNonNull(
                settings,
                "TSV source settings must not be null"
        );
        this.reader = Objects.requireNonNull(
                reader,
                "TSV reader must not be null"
        );
        this.modifiedAt = Objects.requireNonNull(
                modifiedAt,
                "TSV modification time must not be null"
        );
        this.version = Objects.requireNonNull(
                version,
                "TSV version must not be null"
        );
    }

    @Override
    public boolean hasNext() {
        ensureOpen();
        prepareNext();
        return nextItem != null;
    }

    @Override
    public SourceScanItem next() {
        ensureOpen();
        prepareNext();

        if (nextItem == null) {
            throw new NoSuchElementException(
                    "No more TSV source items"
            );
        }

        SourceScanItem current = nextItem;
        nextItem = null;
        return current;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }

        closed = true;

        try {
            reader.close();
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to close TSV source: "
                            + settings.path(),
                    exception
            );
        }
    }

    private void prepareNext() {
        if (nextItem != null || finished) {
            return;
        }

        while (nextItem == null && !finished) {
            String line;

            try {
                line = reader.readLine();
            } catch (IOException exception) {
                throw new IllegalStateException(
                        "Failed to read TSV source at line "
                                + (lineNumber + 1)
                                + ": "
                                + settings.path(),
                        exception
                );
            }

            if (line == null) {
                finished = true;
                return;
            }

            lineNumber++;
            String trimmed = line.trim();

            if (trimmed.isEmpty()
                    || isComment(trimmed)) {
                continue;
            }

            nextItem = parseLine(line);
        }
    }

    private boolean isComment(String trimmedLine) {
        return !settings.commentPrefix().isEmpty()
                && trimmedLine.startsWith(
                settings.commentPrefix()
        );
    }

    private SourceScanItem parseLine(String line) {
        int separator = line.indexOf(settings.delimiter());

        if (separator <= 0
                || separator == line.length() - 1) {
            return new SourceErrorItem(
                    new SourceScanError(
                            descriptor.sourceId(),
                            "line " + lineNumber,
                            "Invalid TSV document. Expected: "
                                    + "<document-id><delimiter><text>"
                    )
            );
        }

        String externalId = line.substring(0, separator);
        String content = line.substring(separator + 1);

        try {
            return new SourceDocumentItem(
                    new SourceDocument(
                            descriptor.sourceId(),
                            externalId,
                            settings.path().toUri(),
                            "",
                            content,
                            "text/tab-separated-values",
                            modifiedAt,
                            version,
                            Map.of(
                                    "source.path",
                                    settings.path().toString(),
                                    "source.line",
                                    Long.toString(lineNumber)
                            )
                    )
            );
        } catch (IllegalArgumentException exception) {
            return new SourceErrorItem(
                    new SourceScanError(
                            descriptor.sourceId(),
                            "line " + lineNumber,
                            exception.getMessage()
                    )
            );
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException(
                    "TSV source scan is closed"
            );
        }
    }
}
