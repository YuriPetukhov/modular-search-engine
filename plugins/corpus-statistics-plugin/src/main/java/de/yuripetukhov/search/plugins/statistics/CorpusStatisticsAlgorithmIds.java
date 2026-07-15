package de.yuripetukhov.search.plugins.statistics;

final class CorpusStatisticsAlgorithmIds {

    static final String SERVICE = "basic-corpus-statistics";

    static final String EXACT = "exact-corpus-statistics";

    static final String SKETCH = "sketch-corpus-statistics";

    static final String DEFAULT_ALGORITHMS = EXACT + "," + SKETCH;

    private CorpusStatisticsAlgorithmIds() {
    }
}
