package de.yuripetukhov.search.runtime;

import java.util.List;

public final class RuntimeBindingKeys {

    public static final String APPLICATION_ENTRYPOINT =
            "application.entrypoint.id";

    public static final String SEARCH_SERVICE =
            "search.service.id";

    public static final String TEXT_ANALYSIS_SERVICE =
            "analysis.service.id";

    public static final String TOKENIZER_ALGORITHM =
            "tokenizer.algorithm.id";

    public static final String BATCH_INDEXING_ALGORITHM =
            "batch.indexing.algorithm.id";

    public static final String INVERTED_INDEX_ALGORITHM =
            "index.algorithm.id";

    public static final String TERM_STATISTICS_INDEX_ALGORITHM =
            "ranking.index.id";

    public static final String RANKING_ALGORITHM =
            "ranking.algorithm.id";

    public static final String TOP_K_ALGORITHM =
            "topk.algorithm.id";

    public static final String SEARCH_STATE_STORE =
            "storage.store.id";

    private static final List<String> REQUIRED_KEYS = List.of(
            APPLICATION_ENTRYPOINT,
            SEARCH_SERVICE,
            TEXT_ANALYSIS_SERVICE,
            TOKENIZER_ALGORITHM,
            BATCH_INDEXING_ALGORITHM,
            INVERTED_INDEX_ALGORITHM,
            TERM_STATISTICS_INDEX_ALGORITHM,
            RANKING_ALGORITHM,
            TOP_K_ALGORITHM,
            SEARCH_STATE_STORE
    );

    private RuntimeBindingKeys() {
    }

    public static List<String> requiredKeys() {
        return REQUIRED_KEYS;
    }
}
