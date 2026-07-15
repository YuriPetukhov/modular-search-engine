package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.Checksums;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.ComparisonDataset;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.ComparisonResult;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.EngineDefinition;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.IndexHandle;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.IndexedDocument;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.Measurement;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.OperationResult;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class ComparisonBenchmarkRunner {

    private static final int WARMUP_ROUNDS = 2;
    private static final int MEASUREMENT_ROUNDS = 5;

    void run(
            ComparisonDataset dataset,
            List<EngineDefinition> engines
    ) {
        verifyEquivalentResults(dataset, engines);

        List<ComparisonResult> results = engines.stream()
                .map(engine -> runComparison(engine, dataset))
                .toList();

        verifyEquivalentChecksums(results);
        printHeader(dataset);
        results.forEach(this::print);
    }

    private void verifyEquivalentResults(
            ComparisonDataset dataset,
            List<EngineDefinition> engines
    ) {
        List<IndexHandle> handles = engines.stream()
                .map(engine -> engine.factory().get())
                .toList();

        try {
            for (IndexedDocument document : dataset.documents()) {
                for (IndexHandle handle : handles) {
                    handle.index().putDocument(
                            document.id(),
                            document.terms()
                    );
                }
            }

            handles.forEach(
                    handle -> prepareForSearch(handle.index())
            );

            InvertedIndexAlgorithm reference =
                    handles.get(0).index();

            for (SearchMode mode : SearchMode.values()) {
                for (List<String> query : dataset.queries()) {
                    List<String> expected = reference.search(
                            query,
                            mode
                    );
                    long expectedCount = expected.size();

                    verifyCounts(
                            handles,
                            query,
                            mode,
                            expectedCount
                    );
                    verifyMaterializedResults(
                            handles,
                            query,
                            mode,
                            expected
                    );
                }
            }
        } finally {
            closeAll(handles);
        }
    }

    private void verifyCounts(
            List<IndexHandle> handles,
            List<String> query,
            SearchMode mode,
            long expectedCount
    ) {
        for (IndexHandle handle : handles) {
            long actualCount = handle
                    .index()
                    .countMatches(query, mode);

            if (actualCount != expectedCount) {
                throw new IllegalStateException(
                        "Different query-only count for "
                                + mode
                                + " query "
                                + query
                                + ": expected="
                                + expectedCount
                                + ", actual="
                                + actualCount
                );
            }
        }
    }

    private void verifyMaterializedResults(
            List<IndexHandle> handles,
            List<String> query,
            SearchMode mode,
            List<String> expected
    ) {
        for (int index = 1;
             index < handles.size();
             index++) {

            List<String> actual = handles
                    .get(index)
                    .index()
                    .search(query, mode);

            if (!expected.equals(actual)) {
                throw new IllegalStateException(
                        "Different results for "
                                + mode
                                + " query "
                                + query
                                + ": expected="
                                + expected
                                + ", actual="
                                + actual
                );
            }
        }
    }

    private ComparisonResult runComparison(
            EngineDefinition engine,
            ComparisonDataset dataset
    ) {
        try (IndexHandle handle = engine.factory().get()) {
            InvertedIndexAlgorithm index = handle.index();
            long buildStarted = System.nanoTime();

            for (IndexedDocument document : dataset.documents()) {
                index.putDocument(
                        document.id(),
                        document.terms()
                );
            }

            prepareForSearch(index);
            long buildNanos = System.nanoTime() - buildStarted;

            warmUp(index, dataset.queries());

            OperationResult countOnly = new OperationResult(
                    measure(
                            index,
                            dataset.queries(),
                            SearchMode.AND,
                            this::executeCountQueries
                    ),
                    measure(
                            index,
                            dataset.queries(),
                            SearchMode.OR,
                            this::executeCountQueries
                    )
            );

            OperationResult materialized = new OperationResult(
                    measure(
                            index,
                            dataset.queries(),
                            SearchMode.AND,
                            this::executeMaterializedQueries
                    ),
                    measure(
                            index,
                            dataset.queries(),
                            SearchMode.OR,
                            this::executeMaterializedQueries
                    )
            );

            return new ComparisonResult(
                    engine.name(),
                    buildNanos,
                    countOnly,
                    materialized
            );
        }
    }

    private void prepareForSearch(InvertedIndexAlgorithm index) {
        if (index instanceof LuceneInvertedIndexAdapter luceneIndex) {
            luceneIndex.prepareForSearch();
        }
    }

    private void warmUp(
            InvertedIndexAlgorithm index,
            List<List<String>> queries
    ) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            executeCountQueries(index, queries, SearchMode.AND);
            executeCountQueries(index, queries, SearchMode.OR);
            executeMaterializedQueries(index, queries, SearchMode.AND);
            executeMaterializedQueries(index, queries, SearchMode.OR);
        }
    }

    private Measurement measure(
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

    private long executeCountQueries(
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

    private long executeMaterializedQueries(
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

    private void verifyEquivalentChecksums(
            List<ComparisonResult> results
    ) {
        Checksums reference = results.get(0).checksums();

        for (int index = 1; index < results.size(); index++) {
            if (!reference.equals(results.get(index).checksums())) {
                throw new IllegalStateException(
                        "Engines returned different result counts"
                );
            }
        }
    }

    private void printHeader(ComparisonDataset dataset) {
        System.out.printf(
                Locale.ROOT,
                "Dataset: documents=%d, queries=%d, "
                        + "terms/document=%d, terms/query=%d%n%n",
                dataset.documents().size(),
                dataset.queries().size(),
                dataset.termsPerDocument(),
                dataset.termsPerQuery()
        );
    }

    private void print(ComparisonResult result) {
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

    private void closeAll(List<IndexHandle> handles) {
        RuntimeException failure = null;

        for (IndexHandle handle : handles) {
            try {
                handle.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }

        if (failure != null) {
            throw failure;
        }
    }

    @FunctionalInterface
    private interface QueryExecutor {

        long execute(
                InvertedIndexAlgorithm index,
                List<List<String>> queries,
                SearchMode mode
        );
    }
}
