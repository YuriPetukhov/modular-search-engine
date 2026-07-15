package de.yuripetukhov.search.spi;

import de.yuripetukhov.search.api.source.SourceScanItem;
import de.yuripetukhov.search.api.source.SourceSyncReport;
import de.yuripetukhov.search.spi.source.DocumentSource;
import de.yuripetukhov.search.spi.source.SourceScan;
import de.yuripetukhov.search.spi.source.SourceSyncException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SearchSpiContractsTest {

    @Test
    void shouldExposeReportFromSourceSyncException() {
        SourceSyncReport report = new SourceSyncReport(
                "source",
                1,
                1,
                0,
                0,
                1,
                10,
                20,
                30,
                60,
                List.of()
        );
        RuntimeException cause = new RuntimeException("failure");
        SourceSyncException exception = new SourceSyncException(
                "Sync failed",
                report,
                cause
        );

        assertSame(report, exception.report());
        assertSame(cause, exception.getCause());
        assertThrows(
                NullPointerException.class,
                () -> new SourceSyncException("Sync failed", null, cause)
        );
    }

    @Test
    void shouldProvideNoOpCloseForDocumentSourceAndScan() {
        DocumentSource source = new DocumentSource() {
            @Override
            public de.yuripetukhov.search.api.source.SourceDescriptor descriptor() {
                throw new UnsupportedOperationException();
            }

            @Override
            public SourceScan openScan(de.yuripetukhov.search.api.source.SourceScanRequest request) {
                throw new UnsupportedOperationException();
            }
        };
        SourceScan scan = new SourceScan() {
            @Override
            public boolean hasNext() {
                return false;
            }

            @Override
            public SourceScanItem next() {
                throw new UnsupportedOperationException();
            }
        };

        assertDoesNotThrow(source::close);
        assertDoesNotThrow(scan::close);
    }
}
