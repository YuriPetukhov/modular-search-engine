package de.yuripetukhov.search.runtime;

public final class RuntimeSettingKeys {

    public static final String STORAGE_PATH =
            "storage.path";

    public static final String STORAGE_LOAD_ON_START =
            "storage.load-on-start";

    public static final String STORAGE_AUTO_SAVE =
            "storage.auto-save";

    public static final String STORAGE_BINARY_MAX_DOCUMENTS =
            "storage.binary.max-documents";

    public static final String STORAGE_BINARY_MAX_TERMS_PER_DOCUMENT =
            "storage.binary.max-terms-per-document";

    public static final String STORAGE_BINARY_MAX_STRING_BYTES =
            "storage.binary.max-string-bytes";

    public static final String INDEXING_EXECUTOR_MAX_THREADS =
            "indexing.executor.max-threads";

    public static final String SOURCE_SYNC_BATCH_SIZE =
            "source.sync.batch-size";

    public static final String DOCUMENT_SOURCES =
            "document.sources";

    public static final String EXACT_SEARCH_SERVICE =
            "exact.search.service.id";

    public static final String EXACT_SEARCH_ALGORITHMS =
            "exact.search.algorithms";

    public static final String EXACT_SEARCH_DEFAULT_ALGORITHM =
            "exact.search.default-algorithm.id";

    public static final String MULTI_PATTERN_SEARCH_SERVICE =
            "pattern.search.service.id";

    public static final String MULTI_PATTERN_SEARCH_ALGORITHMS =
            "pattern.search.algorithms";

    public static final String MULTI_PATTERN_SEARCH_DEFAULT_ALGORITHM =
            "pattern.search.default-algorithm.id";

    public static final String CONTEXT_SEARCH_SERVICE =
            "context.search.service.id";

    public static final String CONTEXT_SEARCH_ALGORITHMS =
            "context.search.algorithms";

    public static final String CONTEXT_SEARCH_DEFAULT_ALGORITHM =
            "context.search.default-algorithm.id";

    public static final String SIMILARITY_SEARCH_SERVICE =
            "similarity.search.service.id";

    public static final String SIMILARITY_SEARCH_ALGORITHMS =
            "similarity.search.algorithms";

    public static final String SIMILARITY_SEARCH_DEFAULT_ALGORITHM =
            "similarity.search.default-algorithm.id";

    public static final String CORPUS_STATISTICS_SERVICE =
            "statistics.corpus.service.id";

    public static final String CORPUS_STATISTICS_ALGORITHMS =
            "statistics.corpus.algorithms";

    public static final String CORPUS_STATISTICS_DEFAULT_ALGORITHM =
            "statistics.corpus.default-algorithm.id";

    public static final String VECTOR_SEARCH_SERVICE =
            "vector.search.service.id";

    public static final String VECTOR_SEARCH_ALGORITHMS =
            "vector.search.algorithms";

    public static final String VECTOR_SEARCH_DEFAULT_ALGORITHM =
            "vector.search.default-algorithm.id";

    public static final String RANKING_BM25_K1 =
            "ranking.bm25.k1";

    public static final String RANKING_BM25_B =
            "ranking.bm25.b";

    private RuntimeSettingKeys() {
    }
}
