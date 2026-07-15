package de.yuripetukhov.search.plugins.similarity;

final class SimilaritySearchAlgorithmIds {

    static final String SIMHASH = "simhash-document-similarity";

    static final String JACCARD = "jaccard-token-similarity";

    static final String SERVICE = "basic-similarity-search";

    static final String DEFAULT_ALGORITHMS = SIMHASH + "," + JACCARD;

    private SimilaritySearchAlgorithmIds() {
    }
}
