package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;

import java.util.List;
import java.util.function.Supplier;

final class ComparisonModels {

    private ComparisonModels() {
    }

    record IndexedDocument(
            String id,
            List<String> terms
    ) {
    }

    record ComparisonDataset(
            List<IndexedDocument> documents,
            List<List<String>> queries,
            int termsPerDocument,
            int termsPerQuery
    ) {
    }

    record Measurement(
            double nanosPerQuery,
            long checksum
    ) {
    }

    record OperationResult(
            Measurement and,
            Measurement or
    ) {
    }

    record Checksums(
            long countAnd,
            long countOr,
            long materializedAnd,
            long materializedOr
    ) {
    }

    record ComparisonResult(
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

    record EngineDefinition(
            String name,
            Supplier<IndexHandle> factory
    ) {
    }

    static final class IndexHandle implements AutoCloseable {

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
                        "Failed to close comparison engine",
                        exception
                );
            }
        }
    }
}
