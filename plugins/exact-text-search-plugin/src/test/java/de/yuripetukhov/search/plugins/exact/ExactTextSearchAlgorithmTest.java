package de.yuripetukhov.search.plugins.exact;

import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExactTextSearchAlgorithmTest {

    @Test
    void naiveFindsAllOverlappingMatches() {
        ExactTextSearchAlgorithm algorithm =
                new NaiveExactTextSearchAlgorithm();

        assertEquals(
                List.of(0, 1, 2),
                algorithm.findAll("aaaa", "aa", true)
        );
    }

    @Test
    void boyerMooreFindsAllOverlappingMatches() {
        ExactTextSearchAlgorithm algorithm =
                new BoyerMooreExactTextSearchAlgorithm();

        assertEquals(
                List.of(0, 1, 2),
                algorithm.findAll("aaaa", "aa", true)
        );
    }

    @Test
    void algorithmsSupportCaseInsensitiveSearch() {
        List<Integer> expected = List.of(0, 14);

        assertEquals(
                expected,
                new NaiveExactTextSearchAlgorithm().findAll(
                        "Search engine SEARCH",
                        "search",
                        false
                )
        );
        assertEquals(
                expected,
                new BoyerMooreExactTextSearchAlgorithm().findAll(
                        "Search engine SEARCH",
                        "search",
                        false
                )
        );
    }

    @Test
    void algorithmsReturnEmptyForEmptyPattern() {
        assertEquals(
                List.of(),
                new NaiveExactTextSearchAlgorithm().findAll(
                        "document text",
                        "",
                        false
                )
        );
        assertEquals(
                List.of(),
                new BoyerMooreExactTextSearchAlgorithm().findAll(
                        "document text",
                        "",
                        false
                )
        );
    }

    @Test
    void algorithmsReturnEmptyWhenPatternDoesNotMatch() {
        assertEquals(
                List.of(),
                new NaiveExactTextSearchAlgorithm().findAll(
                        "document text",
                        "missing",
                        false
                )
        );
        assertEquals(
                List.of(),
                new BoyerMooreExactTextSearchAlgorithm().findAll(
                        "document text",
                        "missing",
                        false
                )
        );
    }
}
