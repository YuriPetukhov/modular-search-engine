package de.yuripetukhov.search.plugins.context;

final class ContextSearchAlgorithmIds {

    static final String NAIVE = "naive-exact-search";

    static final String BOYER_MOORE = "boyer-moore-exact-search";

    static final String SERVICE = "basic-context-search";

    static final String DEFAULT_ALGORITHMS = NAIVE + "," + BOYER_MOORE;

    private ContextSearchAlgorithmIds() {
    }
}
