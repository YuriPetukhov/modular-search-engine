package de.yuripetukhov.search.plugins.pattern;

final class MultiPatternSearchAlgorithmIds {

    static final String NAIVE = "naive-multi-pattern-search";

    static final String AHO_CORASICK = "aho-corasick-multi-pattern-search";

    static final String SERVICE = "basic-multi-pattern-search";

    static final String DEFAULT_ALGORITHMS = NAIVE + "," + AHO_CORASICK;

    private MultiPatternSearchAlgorithmIds() {
    }
}
