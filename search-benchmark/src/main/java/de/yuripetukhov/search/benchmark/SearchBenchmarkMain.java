package de.yuripetukhov.search.benchmark;

import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.plugins.index.hash.HashInvertedIndexAlgorithm;
import de.yuripetukhov.search.plugins.index.sorted.SortedInvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

public final class SearchBenchmarkMain {

    private static final int DEFAULT_DOCUMENT_COUNT = 10_000;
    private static final int DEFAULT_QUERY_COUNT = 500;
    private static final int VOCABULARY_SIZE = 1_000;
    private static final int HOT_VOCABULARY_SIZE = 50;
    private static final int TERMS_PER_DOCUMENT = 30;
    private static final int HOT_TERMS_PER_DOCUMENT = 5;
    private static final int TERMS_PER_QUERY = 3;
    private static final int WARMUP_ROUNDS = 2;
    private static final int MEASUREMENT_ROUNDS = 5;
    private static final long RANDOM_SEED = 42L;

    private SearchBenchmarkMain() {
    }

    public static void main(String[] args) {
        int documentCount = argumentOrDefault(
                args,
                0,
                DEFAULT_DOCUMENT_COUNT
        );
        int queryCount = argumentOrDefault(
                args,
                1,
                DEFAULT_QUERY_COUNT
        );

        BenchmarkDataset dataset = createDataset(
                documentCount,
                queryCount
        );

        verifyEquivalentResults(dataset);

        BenchmarkResult sorted = runBenchmark(
                "two-pointer sorted postings",
                SortedInvertedIndexAlgorithm::new,
                dataset
        );

        BenchmarkResult hash = runBenchmark(
                "HashSet postings",
                HashInvertedIndexAlgorithm::new,
                dataset
        );

        verifyEquivalent(sorted, hash);

        print(sorted);
        print(hash);
    }

    private static void verifyEquivalentResults(
            BenchmarkDataset dataset
    ) {
        InvertedIndexAlgorithm sorted =
                new SortedInvertedIndexAlgorithm();
        InvertedIndexAlgorithm hash =
                new HashInvertedIndexAlgorithm();

        for (IndexedDocument document : dataset.documents()) {
            sorted.putDocument(document.id(), document.terms());
            hash.putDocument(document.id(), document.terms());
        }

        for (SearchMode mode : SearchMode.values()) {
            for (List<String> query : dataset.queries()) {
                List<String> sortedResult = sorted.search(query, mode);
                List<String> hashResult = hash.search(query, mode);

                if (!sortedResult.equals(hashResult)) {
                    throw new IllegalStateException(
                            "Different results for "
                                    + mode
                                    + " query "
                                    + query
                    );
                }

                long expectedCount = sortedResult.size();

                if (sorted.countMatches(query, mode)
                        != expectedCount
                        || hash.countMatches(query, mode)
                        != expectedCount) {

                    throw new IllegalStateException(
                            "Query-only count differs from "
                                    + "materialized result for "
                                    + mode
                                    + " query "
                                    + query
                    );
                }
            }
        }
    }

    private static BenchmarkResult runBenchmark(
            String name,
            Supplier<InvertedIndexAlgorithm> factory,
            BenchmarkDataset dataset
    ) {
        InvertedIndexAlgorithm index = factory.get();

        long buildStarted = System.nanoTime();

        for (IndexedDocument document : dataset.documents()) {
            index.putDocument(document.id(), document.terms());
        }

        long buildNanos = System.nanoTime() - buildStarted;

        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            executeCountQueries(
                    index,
                    dataset.queries(),
                    SearchMode.AND
            );
            executeCountQueries(
                    index,
                    dataset.queries(),
                    SearchMode.OR
            );
            executeMaterializedQueries(
                    index,
                    dataset.queries(),
                    SearchMode.AND
            );
            executeMaterializedQueries(
                    index,
                    dataset.queries(),
                    SearchMode.OR
            );
        }

        OperationResult countOnly = new OperationResult(
                measure(
                        index,
                        dataset.queries(),
                        SearchMode.AND,
                        SearchBenchmarkMain::executeCountQueries
                ),
                measure(
                        index,
                        dataset.queries(),
                        SearchMode.OR,
                        SearchBenchmarkMain::executeCountQueries
                )
        );

        OperationResult materialized = new OperationResult(
                measure(
                        index,
                        dataset.queries(),
                        SearchMode.AND,
                        SearchBenchmarkMain::executeMaterializedQueries
                ),
                measure(
                        index,
                        dataset.queries(),
                        SearchMode.OR,
                        SearchBenchmarkMain::executeMaterializedQueries
                )
        );

        return new BenchmarkResult(
                name,
                buildNanos,
                countOnly,
                materialized
        );
    }

    private static Measurement measure(
            InvertedIndexAlgorithm index,
            List<List<String>> queries,
            SearchMode mode,
            QueryExecutor executor
    ) {
        List<Long> nanosPerRound = new ArrayList<>();
        long checksum = 0L;

        for (int round = 0;
             round < MEASUREMENT_ROUNDS;
             round++) {

            long started = System.nanoTime();
            checksum = executor.execute(index, queries, mode);
            nanosPerRound.add(System.nanoTime() - started);
        }

        nanosPerRound.sort(Comparator.naturalOrder());
        long medianRoundNanos = nanosPerRound.get(
                nanosPerRound.size() / 2
        );

        return new Measurement(
                medianRoundNanos / (double) queries.size(),
                checksum
        );
    }

    private static long executeCountQueries(
            InvertedIndexAlgorithm index,
            List<List<String>> queries,
            SearchMode mode
    ) {
        long checksum = 0L;

        for (List<String> query : queries) {
            checksum += index.countMatches(query, mode);
        }

        return checksum;
    }

    private static long executeMaterializedQueries(
            InvertedIndexAlgorithm index,
            List<List<String>> queries,
            SearchMode mode
    ) {
        long checksum = 0L;

        for (List<String> query : queries) {
            checksum += index.search(query, mode).size();
        }

        return checksum;
    }

    private static BenchmarkDataset createDataset(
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

        return new BenchmarkDataset(
                List.copyOf(documents),
                List.copyOf(queries)
        );
    }

    private static List<String> createVocabulary() {
        List<String> vocabulary = new ArrayList<>();

        for (int index = 0; index < VOCABULARY_SIZE; index++) {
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

    private static void verifyEquivalent(
            BenchmarkResult left,
            BenchmarkResult right
    ) {
        if (!left.checksums().equals(right.checksums())) {
            throw new IllegalStateException(
                    "Algorithms returned different result counts"
            );
        }
    }

    private static void print(BenchmarkResult result) {
        System.out.printf(
                Locale.ROOT,
                "%s%n  build: %.3f ms%n"
                        + "  query-only count:%n"
                        + "    AND: %.3f us/query, checksum=%d%n"
                        + "    OR:  %.3f us/query, checksum=%d%n"
                        + "  full materialization:%n"
                        + "    AND: %.3f us/query, checksum=%d%n"
                        + "    OR:  %.3f us/query, checksum=%d%n%n",
                result.name(),
                result.buildNanos() / 1_000_000.0,
                result.countOnly().and().nanosPerQuery() / 1_000.0,
                result.countOnly().and().checksum(),
                result.countOnly().or().nanosPerQuery() / 1_000.0,
                result.countOnly().or().checksum(),
                result.materialized().and().nanosPerQuery()
                        / 1_000.0,
                result.materialized().and().checksum(),
                result.materialized().or().nanosPerQuery()
                        / 1_000.0,
                result.materialized().or().checksum()
        );
    }

    private static int argumentOrDefault(
            String[] args,
            int index,
            int defaultValue
    ) {
        if (args.length <= index) {
            return defaultValue;
        }

        int value = Integer.parseInt(args[index]);

        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Benchmark arguments must be positive"
            );
        }

        return value;
    }

    @FunctionalInterface
    private interface QueryExecutor {

        long execute(
                InvertedIndexAlgorithm index,
                List<List<String>> queries,
                SearchMode mode
        );
    }

    private record IndexedDocument(
            String id,
            List<String> terms
    ) {
    }

    private record BenchmarkDataset(
            List<IndexedDocument> documents,
            List<List<String>> queries
    ) {
    }

    private record Measurement(
            double nanosPerQuery,
            long checksum
    ) {
    }

    private record OperationResult(
            Measurement and,
            Measurement or
    ) {
    }

    private record Checksums(
            long countAnd,
            long countOr,
            long materializedAnd,
            long materializedOr
    ) {
    }

    private record BenchmarkResult(
            String name,
            long buildNanos,
            OperationResult countOnly,
            OperationResult materialized
    ) {

        Checksums checksums() {
            return new Checksums(
                    countOnly.and().checksum(),
                    countOnly.or().checksum(),
                    materialized.and().checksum(),
                    materialized.or().checksum()
            );
        }
    }
}
