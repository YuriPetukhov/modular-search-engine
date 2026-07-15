package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.api.search.SearchMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LuceneInvertedIndexAdapterTest {

    @Test
    void supportsAndAndOrSearch() {
        try (LuceneInvertedIndexAdapter index =
                     new LuceneInvertedIndexAdapter()) {

            index.putDocument(
                    "d1",
                    List.of("java", "algorithms", "structures")
            );
            index.putDocument(
                    "d2",
                    List.of("java", "collections", "streams")
            );
            index.putDocument(
                    "d3",
                    List.of("search", "algorithms", "indexes")
            );

            assertSearchAndCount(
                    index,
                    List.of("java", "algorithms"),
                    SearchMode.AND,
                    List.of("d1")
            );

            assertSearchAndCount(
                    index,
                    List.of("java", "algorithms"),
                    SearchMode.OR,
                    List.of("d1", "d2", "d3")
            );

            assertEquals(3, index.documentCount());
        }
    }

    @Test
    void replacesDocumentWithSameId() {
        try (LuceneInvertedIndexAdapter index =
                     new LuceneInvertedIndexAdapter()) {

            index.putDocument(
                    "d1",
                    List.of("java", "algorithms")
            );

            assertSearchAndCount(
                    index,
                    List.of("algorithms"),
                    SearchMode.AND,
                    List.of("d1")
            );

            index.putDocument(
                    "d1",
                    List.of("java", "streams")
            );

            assertSearchAndCount(
                    index,
                    List.of("algorithms"),
                    SearchMode.AND,
                    List.of()
            );

            assertSearchAndCount(
                    index,
                    List.of("streams"),
                    SearchMode.AND,
                    List.of("d1")
            );

            assertEquals(1, index.documentCount());
        }
    }

    @Test
    void normalizesTermsAndReturnsDeterministicOrder() {
        try (LuceneInvertedIndexAdapter index =
                     new LuceneInvertedIndexAdapter()) {

            index.putDocument("d2", List.of("java", " java "));
            index.putDocument("d1", List.of("java"));

            assertSearchAndCount(
                    index,
                    List.of(" java ", "java"),
                    SearchMode.OR,
                    List.of("d1", "d2")
            );

            assertSearchAndCount(
                    index,
                    List.of(),
                    SearchMode.AND,
                    List.of()
            );

            assertSearchAndCount(
                    index,
                    List.of("missing"),
                    SearchMode.OR,
                    List.of()
            );
        }
    }

    @Test
    void supportsExplicitPreparationWithoutBreakingAutomaticRefresh() {
        try (LuceneInvertedIndexAdapter index =
                     new LuceneInvertedIndexAdapter()) {

            index.putDocument("d1", List.of("java"));
            index.prepareForSearch();
            index.prepareForSearch();

            assertSearchAndCount(
                    index,
                    List.of("java"),
                    SearchMode.AND,
                    List.of("d1")
            );

            index.putDocument("d2", List.of("java"));

            assertSearchAndCount(
                    index,
                    List.of("java"),
                    SearchMode.AND,
                    List.of("d1", "d2")
            );
        }
    }

    @Test
    void rejectsOperationsAfterClose() {
        LuceneInvertedIndexAdapter index =
                new LuceneInvertedIndexAdapter();

        index.close();

        assertThrows(
                IllegalStateException.class,
                index::documentCount
        );
        assertThrows(
                IllegalStateException.class,
                index::prepareForSearch
        );
        assertThrows(
                IllegalStateException.class,
                () -> index.countMatches(
                        List.of("java"),
                        SearchMode.AND
                )
        );
    }

    private void assertSearchAndCount(
            LuceneInvertedIndexAdapter index,
            List<String> terms,
            SearchMode mode,
            List<String> expected
    ) {
        assertEquals(expected, index.search(terms, mode));
        assertEquals(
                expected.size(),
                index.countMatches(terms, mode)
        );
    }
}
