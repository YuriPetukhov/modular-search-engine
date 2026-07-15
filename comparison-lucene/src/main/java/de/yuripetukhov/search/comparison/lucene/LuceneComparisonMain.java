package de.yuripetukhov.search.comparison.lucene;

import de.yuripetukhov.search.comparison.lucene.ComparisonModels.ComparisonDataset;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.EngineDefinition;
import de.yuripetukhov.search.comparison.lucene.ComparisonModels.IndexHandle;
import de.yuripetukhov.search.plugins.index.hash.HashInvertedIndexAlgorithm;
import de.yuripetukhov.search.plugins.index.sorted.SortedInvertedIndexAlgorithm;
import org.apache.lucene.util.Version;

import java.util.List;

public final class LuceneComparisonMain {

    private static final int DEFAULT_DOCUMENT_COUNT = 10_000;
    private static final int DEFAULT_QUERY_COUNT = 500;

    private LuceneComparisonMain() {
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

        ComparisonDataset dataset = new ComparisonDatasetFactory()
                .create(documentCount, queryCount);

        List<EngineDefinition> engines = List.of(
                new EngineDefinition(
                        "two-pointer sorted postings",
                        () -> IndexHandle.of(
                                new SortedInvertedIndexAlgorithm()
                        )
                ),
                new EngineDefinition(
                        "HashSet postings",
                        () -> IndexHandle.of(
                                new HashInvertedIndexAlgorithm()
                        )
                ),
                new EngineDefinition(
                        "Apache Lucene " + Version.LATEST,
                        () -> IndexHandle.of(
                                new LuceneInvertedIndexAdapter()
                        )
                )
        );

        new ComparisonBenchmarkRunner().run(dataset, engines);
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
                    "Comparison arguments must be positive"
            );
        }

        return value;
    }
}
