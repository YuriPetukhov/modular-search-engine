package de.yuripetukhov.search.plugins.source.tsv;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.source.SourceDocumentItem;
import de.yuripetukhov.search.api.source.SourceErrorItem;
import de.yuripetukhov.search.api.source.SourceScanRequest;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.SourceScan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TsvDocumentSourceProviderTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void streamsValidRowsAndReportsMalformedRows()
            throws Exception {
        Path file = temporaryDirectory.resolve("documents.tsv");
        Files.writeString(
                file,
                "# document-id<TAB>text\n"
                        + "d1\tJava algorithms\n"
                        + "broken row\n"
                        + "d2\tSearch indexes\n",
                StandardCharsets.UTF_8
        );

        SourceDescriptor descriptor = new SourceDescriptor(
                "sample",
                "tsv",
                Map.of("path", file.toString())
        );
        TsvDocumentSourceProvider provider =
                new TsvDocumentSourceProvider();

        try (DocumentSource source = provider.create(descriptor);
             SourceScan scan = source.openScan(
                     SourceScanRequest.fullScan()
             )) {

            assertTrue(scan.hasNext());
            SourceDocumentItem first = assertInstanceOf(
                    SourceDocumentItem.class,
                    scan.next()
            );
            assertEquals("d1", first.document().externalId());
            assertEquals("Java algorithms", first.document().content());

            SourceErrorItem error = assertInstanceOf(
                    SourceErrorItem.class,
                    scan.next()
            );
            assertEquals("line 3", error.error().itemReference());

            SourceDocumentItem second = assertInstanceOf(
                    SourceDocumentItem.class,
                    scan.next()
            );
            assertEquals("d2", second.document().externalId());
            assertFalse(scan.hasNext());
        }
    }
}
