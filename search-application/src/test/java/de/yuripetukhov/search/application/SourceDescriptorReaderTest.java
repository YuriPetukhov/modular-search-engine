package de.yuripetukhov.search.application;

import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.runtime.MapRuntimeSettings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SourceDescriptorReaderTest {

    @Test
    void readsMultipleNamedSourceInstances() {
        SourceDescriptorReader reader =
                new SourceDescriptorReader();
        MapRuntimeSettings settings = new MapRuntimeSettings(
                Map.of(
                        "document.sources", "wiki, manuals",
                        "document.source.wiki.type", "tsv",
                        "document.source.wiki.path", "data/wiki.tsv",
                        "document.source.manuals.type", "tsv",
                        "document.source.manuals.path", "data/manuals.tsv",
                        "source.sync.batch-size", "250"
                )
        );

        List<SourceDescriptor> descriptors = reader.read(settings);

        assertEquals(
                List.of("wiki", "manuals"),
                descriptors.stream()
                        .map(SourceDescriptor::sourceId)
                        .toList()
        );
        assertEquals("tsv", descriptors.get(0).typeId());
        assertEquals(
                "data/wiki.tsv",
                descriptors.get(0).requiredProperty("path")
        );
        assertEquals(250, reader.batchSize(settings));
    }

    @Test
    void rejectsMissingTypeAndNonPositiveBatchSize() {
        SourceDescriptorReader reader =
                new SourceDescriptorReader();

        assertThrows(
                IllegalStateException.class,
                () -> reader.read(new MapRuntimeSettings(
                        Map.of(
                                "document.sources", "wiki",
                                "document.source.wiki.path", "wiki.tsv"
                        )
                ))
        );
        assertThrows(
                IllegalStateException.class,
                () -> reader.batchSize(new MapRuntimeSettings(
                        Map.of("source.sync.batch-size", "0")
                ))
        );
    }
}
