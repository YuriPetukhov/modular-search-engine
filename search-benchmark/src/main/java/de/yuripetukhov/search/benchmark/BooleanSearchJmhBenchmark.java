package de.yuripetukhov.search.benchmark;

import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.comparison.lucene.LuceneInvertedIndexAdapter;
import de.yuripetukhov.search.plugins.index.hash.HashInvertedIndexAlgorithm;
import de.yuripetukhov.search.plugins.index.sorted.SortedInvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 5, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Fork(2)
public class BooleanSearchJmhBenchmark {

    @Benchmark
    public long queryOnlyCount(
            SearchState state,
            QueryCursor cursor
    ) {
        return state.index().countMatches(
                cursor.next(state),
                state.mode()
        );
    }

    @Benchmark
    public List<String> fullMaterialization(
            SearchState state,
            QueryCursor cursor
    ) {
        return state.index().search(
                cursor.next(state),
                state.mode()
        );
    }

    @State(Scope.Benchmark)
    public static class SearchState {

        private static final int VOCABULARY_SIZE = 1_000;
        private static final int HOT_VOCABULARY_SIZE = 50;
        private static final int TERMS_PER_DOCUMENT = 30;
        private static final int HOT_TERMS_PER_DOCUMENT = 5;
        private static final int TERMS_PER_QUERY = 3;
        private static final long RANDOM_SEED = 42L;

        private static final Map<String, Supplier<IndexHandle>>
                ENGINE_FACTORIES = Map.of(
                "sorted",
                () -> IndexHandle.of(
                        new SortedInvertedIndexAlgorithm()
                ),
                "hash",
                () -> IndexHandle.of(
                        new HashInvertedIndexAlgorithm()
                ),
                "lucene",
                () -> IndexHandle.of(
                        new LuceneInvertedIndexAdapter()
                )
        );

        @Param({"sorted", "hash", "lucene"})
        public String engine;

        @Param({"AND", "OR"})
        public SearchMode mode;

        @Param({"10000"})
        public int documentCount;

        @Param({"500"})
        public int queryCount;

        private IndexHandle handle;
        private List<List<String>> queries;

        @Setup(Level.Trial)
        public void setUp() {
            Dataset dataset = createDataset(
                    documentCount,
                    queryCount
            );

            Supplier<IndexHandle> factory =
                    ENGINE_FACTORIES.get(engine);

            if (factory == null) {
                throw new IllegalArgumentException(
                        "Unknown benchmark engine: " + engine
                );
            }

            handle = factory.get();

            for (IndexedDocument document : dataset.documents()) {
                handle.index().putDocument(
                        document.id(),
                        document.terms()
                );
            }

            prepareForSearch();
            queries = dataset.queries();
            verifyCountContract();
        }

        @TearDown(Level.Trial)
        public void tearDown() {
            handle.close();
        }

        InvertedIndexAlgorithm index() {
            return handle.index();
        }

        SearchMode mode() {
            return mode;
        }

        List<String> query(int index) {
            return queries.get(index);
        }

        int queryCount() {
            return queries.size();
        }

        private void prepareForSearch() {
            if (handle.index()
                    instanceof LuceneInvertedIndexAdapter luceneIndex) {
                luceneIndex.prepareForSearch();
            }
        }

        private void verifyCountContract() {
            for (SearchMode searchMode : SearchMode.values()) {
                for (List<String> query : queries) {
                    long expected = handle
                            .index()
                            .search(query, searchMode)
                            .size();
                    long actual = handle
                            .index()
                            .countMatches(query, searchMode);

                    if (expected != actual) {
                        throw new IllegalStateException(
                                "Count contract mismatch for engine="
                                        + engine
                                        + ", mode="
                                        + searchMode
                                        + ", query="
                                        + query
                        );
                    }
                }
            }
        }

        private static Dataset createDataset(
                int documentCount,
                int queryCount
        ) {
            Random random = new Random(RANDOM_SEED);
            List<String> vocabulary = createVocabulary();
            List<IndexedDocument> documents = new ArrayList<>();

            for (int documentIndex = 0;
                 documentIndex < documentCount;
                 documentIndex++) {

                Set<String> terms = new LinkedHashSet<>();

                while (terms.size() < HOT_TERMS_PER_DOCUMENT) {
                    terms.add(vocabulary.get(
                            random.nextInt(HOT_VOCABULARY_SIZE)
                    ));
                }

                while (terms.size() < TERMS_PER_DOCUMENT) {
                    terms.add(vocabulary.get(
                            random.nextInt(vocabulary.size())
                    ));
                }

                documents.add(
                        new IndexedDocument(
                                "d" + String.format(
                                        Locale.ROOT,
                                        "%06d",
                                        documentIndex
                                ),
                                List.copyOf(terms)
                        )
                );
            }

            List<List<String>> queries = new ArrayList<>();

            for (int queryIndex = 0;
                 queryIndex < queryCount;
                 queryIndex++) {

                Set<String> terms = new LinkedHashSet<>();

                while (terms.size() < TERMS_PER_QUERY) {
                    terms.add(vocabulary.get(
                            random.nextInt(HOT_VOCABULARY_SIZE)
                    ));
                }

                queries.add(List.copyOf(terms));
            }

            return new Dataset(
                    List.copyOf(documents),
                    List.copyOf(queries)
            );
        }

        private static List<String> createVocabulary() {
            List<String> vocabulary = new ArrayList<>();

            for (int index = 0;
                 index < VOCABULARY_SIZE;
                 index++) {

                vocabulary.add(
                        "term" + String.format(
                                Locale.ROOT,
                                "%04d",
                                index
                        )
                );
            }

            return Collections.unmodifiableList(vocabulary);
        }
    }

    @State(Scope.Thread)
    public static class QueryCursor {

        private int index;

        @Setup(Level.Iteration)
        public void reset() {
            index = 0;
        }

        List<String> next(SearchState state) {
            List<String> query = state.query(index);
            index++;

            if (index == state.queryCount()) {
                index = 0;
            }

            return query;
        }
    }

    private record IndexedDocument(
            String id,
            List<String> terms
    ) {
    }

    private record Dataset(
            List<IndexedDocument> documents,
            List<List<String>> queries
    ) {
    }

    private static final class IndexHandle implements AutoCloseable {

        private final InvertedIndexAlgorithm index;
        private final AutoCloseable closeable;

        private IndexHandle(
                InvertedIndexAlgorithm index,
                AutoCloseable closeable
        ) {
            this.index = index;
            this.closeable = closeable;
        }

        static IndexHandle of(InvertedIndexAlgorithm index) {
            AutoCloseable closeable =
                    index instanceof AutoCloseable value
                            ? value
                            : () -> {
                            };

            return new IndexHandle(index, closeable);
        }

        InvertedIndexAlgorithm index() {
            return index;
        }

        @Override
        public void close() {
            try {
                closeable.close();
            } catch (RuntimeException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IllegalStateException(
                        "Failed to close benchmark engine",
                        exception
                );
            }
        }
    }
}
