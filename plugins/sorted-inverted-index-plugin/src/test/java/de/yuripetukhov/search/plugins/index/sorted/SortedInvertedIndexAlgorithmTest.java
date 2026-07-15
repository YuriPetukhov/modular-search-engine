package de.yuripetukhov.search.plugins.index.sorted;

import de.yuripetukhov.search.api.search.SearchMode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortedInvertedIndexAlgorithmTest {

    @Test
    void performsAndAndOrSearchWithTwoPointers() {
        SortedInvertedIndexAlgorithm index =
                new SortedInvertedIndexAlgorithm();

        index.putDocument("d1", List.of("java", "algorithms"));
        index.putDocument("d2", List.of("java", "streams"));
        index.putDocument("d3", List.of("search", "algorithms"));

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
    }

    @Test
    void replacesOldPostingsDuringReindexing() {
        SortedInvertedIndexAlgorithm index =
                new SortedInvertedIndexAlgorithm();

        index.putDocument("d1", List.of("java", "algorithms"));
        index.putDocument("d1", List.of("streams"));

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
    }

    @Test
    void countMatchesHandlesSingleDuplicateAndUnknownTerms() {
        SortedInvertedIndexAlgorithm index =
                new SortedInvertedIndexAlgorithm();

        index.putDocument("d1", List.of("java", "algorithms"));
        index.putDocument("d2", List.of("java"));

        assertSearchAndCount(
                index,
                List.of("java"),
                SearchMode.AND,
                List.of("d1", "d2")
        );
        assertSearchAndCount(
                index,
                List.of("java", "java"),
                SearchMode.OR,
                List.of("d1", "d2")
        );
        assertSearchAndCount(
                index,
                List.of("unknown"),
                SearchMode.OR,
                List.of()
        );
        assertSearchAndCount(
                index,
                List.of("java", "unknown"),
                SearchMode.AND,
                List.of()
        );
    }

    @Test
    void optimizedCountMatchesEqualsMaterializedSearchForRandomData() {
        Random random = new Random(42L);
        SortedInvertedIndexAlgorithm index =
                new SortedInvertedIndexAlgorithm();

        int vocabularySize = 40;

        for (int documentIndex = 0;
             documentIndex < 300;
             documentIndex++) {

            Set<String> terms = new LinkedHashSet<>();
            int termCount = 1 + random.nextInt(12);

            while (terms.size() < termCount) {
                terms.add("term" + random.nextInt(vocabularySize));
            }

            index.putDocument(
                    "d" + String.format("%04d", documentIndex),
                    List.copyOf(terms)
            );
        }

        for (int queryIndex = 0;
             queryIndex < 250;
             queryIndex++) {

            List<String> query = new ArrayList<>();
            int queryTermCount = 1 + random.nextInt(12);

            for (int termIndex = 0;
                 termIndex < queryTermCount;
                 termIndex++) {

                query.add(
                        "term" + random.nextInt(vocabularySize + 5)
                );
            }

            for (SearchMode mode : SearchMode.values()) {
                assertEquals(
                        index.search(query, mode).size(),
                        index.countMatches(query, mode),
                        () -> "Count mismatch for mode="
                                + mode
                                + ", query="
                                + query
                );
            }
        }
    }

    private void assertSearchAndCount(
            SortedInvertedIndexAlgorithm index,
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
