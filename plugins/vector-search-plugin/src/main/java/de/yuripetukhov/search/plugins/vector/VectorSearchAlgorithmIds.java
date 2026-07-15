package de.yuripetukhov.search.plugins.vector;

final class VectorSearchAlgorithmIds {

    static final String SERVICE = "basic-vector-search";
    static final String HASHING = "hashing-vector-search";
    static final String TF_IDF = "tfidf-vector-search";
    static final String DEFAULT_ALGORITHMS = HASHING + "," + TF_IDF;

    private VectorSearchAlgorithmIds() {
    }
}
