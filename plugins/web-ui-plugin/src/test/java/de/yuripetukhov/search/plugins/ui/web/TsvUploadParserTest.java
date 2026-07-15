package de.yuripetukhov.search.plugins.ui.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TsvUploadParserTest {

    private final TsvUploadParser parser = new TsvUploadParser();

    @Test
    void parsesDocumentsAndSkipsComments() {
        var documents = parser.parse("""
                # comment
                d1\tJava algorithms

                d2\tSearch engine
                """);

        assertEquals(2, documents.size());
        assertEquals("d1", documents.get(0).id());
        assertEquals("Search engine", documents.get(1).text());
    }

    @Test
    void rejectsMalformedRows() {
        assertThrows(
                IllegalArgumentException.class,
                () -> parser.parse("missing-tab")
        );
    }
}
