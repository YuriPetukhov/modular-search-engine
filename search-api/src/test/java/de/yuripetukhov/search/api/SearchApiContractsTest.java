package de.yuripetukhov.search.api;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.source.SourceDescriptor;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchApiContractsTest {

    @Test
    void shouldParseSearchModeIgnoringCaseAndWhitespace() {
        assertEquals(SearchMode.AND, SearchMode.parse(" and "));
        assertEquals(SearchMode.OR, SearchMode.parse("Or"));
        assertThrows(IllegalArgumentException.class, () -> SearchMode.parse("xor"));
    }

    @Test
    void shouldNormalizeDocumentFields() {
        Document document = new Document(" doc-1 ", " text ", " title ", null);

        assertEquals("doc-1", document.id());
        assertEquals("text", document.text());
        assertEquals("title", document.title());
        assertThrows(IllegalArgumentException.class, () -> new Document(" ", "text"));
        assertThrows(IllegalArgumentException.class, () -> new Document("id", " "));
    }

    @Test
    void shouldDefensivelyCopyAnalysisTokens() {
        List<String> tokens = new ArrayList<>(List.of("alpha"));
        TextAnalysisResult result = new TextAnalysisResult("alpha", tokens);
        tokens.add("beta");

        assertEquals(List.of("alpha"), result.tokens());
        assertEquals(1, result.tokenCount());
        assertThrows(UnsupportedOperationException.class, () -> result.tokens().add("gamma"));
    }

    @Test
    void shouldNormalizeAndProtectSourceProperties() {
        Map<String, String> properties = new LinkedHashMap<>();
        properties.put(" path ", " data.tsv ");
        SourceDescriptor descriptor = new SourceDescriptor(" source-1 ", " tsv ", properties);
        properties.put("other", "value");

        assertEquals("source-1", descriptor.sourceId());
        assertEquals("tsv", descriptor.typeId());
        assertEquals("data.tsv", descriptor.requiredProperty("path"));
        assertEquals(Map.of("path", "data.tsv"), descriptor.properties());
        assertThrows(UnsupportedOperationException.class, () -> descriptor.properties().put("x", "y"));
        assertThrows(IllegalArgumentException.class, () -> new SourceDescriptor("bad id", "tsv", Map.of()));
    }

    @Test
    void shouldRejectDuplicateDocumentsInSnapshot() {
        StoredDocumentSnapshot first = new StoredDocumentSnapshot(
                "doc-1",
                "text",
                "",
                null,
                List.of("text")
        );
        StoredDocumentSnapshot duplicate = new StoredDocumentSnapshot(
                "doc-1",
                "other",
                "",
                null,
                List.of("other")
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new SearchStateSnapshot(List.of(first, duplicate))
        );

        assertTrue(exception.getMessage().contains("Duplicate document ID"));
        assertEquals(0, SearchStateSnapshot.empty().documentCount());
    }
}
