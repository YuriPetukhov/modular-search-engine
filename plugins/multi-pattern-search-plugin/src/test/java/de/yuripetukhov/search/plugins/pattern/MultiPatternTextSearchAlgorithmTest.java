package de.yuripetukhov.search.plugins.pattern;

import de.yuripetukhov.search.spi.pattern.MultiPatternTextSearchAlgorithm;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MultiPatternTextSearchAlgorithmTest {

    @Test
    void naiveFindsMultiplePatterns() {
        assertMatches(new NaiveMultiPatternTextSearchAlgorithm());
    }

    @Test
    void ahoCorasickFindsMultiplePatterns() {
        assertMatches(new AhoCorasickMultiPatternTextSearchAlgorithm());
    }

    @Test
    void algorithmsSupportCaseInsensitiveSearch() {
        List<String> patterns = List.of("search", "ENGINE");
        Map<String, List<Integer>> expected = Map.of(
                "search",
                List.of(0, 18),
                "ENGINE",
                List.of(7)
        );

        assertEquals(
                expected,
                new NaiveMultiPatternTextSearchAlgorithm().findAll(
                        "Search engine and SEARCH",
                        patterns,
                        false
                )
        );
        assertEquals(
                expected,
                new AhoCorasickMultiPatternTextSearchAlgorithm().findAll(
                        "Search engine and SEARCH",
                        patterns,
                        false
                )
        );
    }

    @Test
    void ahoCorasickSupportsOverlappingPatterns() {
        MultiPatternTextSearchAlgorithm algorithm =
                new AhoCorasickMultiPatternTextSearchAlgorithm();

        assertEquals(
                Map.of(
                        "he",
                        List.of(1, 5),
                        "she",
                        List.of(0, 4),
                        "hers",
                        List.of()
                ),
                algorithm.findAll(
                        "she she",
                        List.of("he", "she", "hers"),
                        true
                )
        );
    }

    private void assertMatches(MultiPatternTextSearchAlgorithm algorithm) {
        assertEquals(
                Map.of(
                        "aba",
                        List.of(0, 2),
                        "bab",
                        List.of(1),
                        "missing",
                        List.of()
                ),
                algorithm.findAll(
                        "ababa",
                        List.of("aba", "bab", "missing"),
                        true
                )
        );
    }
}
