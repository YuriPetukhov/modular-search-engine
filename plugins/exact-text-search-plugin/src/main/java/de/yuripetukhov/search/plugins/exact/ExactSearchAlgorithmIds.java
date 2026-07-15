package de.yuripetukhov.search.plugins.exact;

final class ExactSearchAlgorithmIds {

    static final String NAIVE = "naive-exact-search";

    static final String BOYER_MOORE = "boyer-moore-exact-search";

    static final String SERVICE = "basic-exact-search";

    static final String DEFAULT_ALGORITHMS = NAIVE + "," + BOYER_MOORE;

    private ExactSearchAlgorithmIds() {
    }
}
