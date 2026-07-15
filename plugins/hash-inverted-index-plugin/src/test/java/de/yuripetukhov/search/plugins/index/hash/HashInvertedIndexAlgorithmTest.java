package de.yuripetukhov.search.plugins.index.hash;

import de.yuripetukhov.search.api.search.SearchMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HashInvertedIndexAlgorithmTest {

    @Test
    void performsAndAndOrSearchWithHashSets() {
        HashInvertedIndexAlgorithm index =
                new HashInvertedIndexAlgorithm();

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

    private void assertSearchAndCount(
            HashInvertedIndexAlgorithm index,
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
