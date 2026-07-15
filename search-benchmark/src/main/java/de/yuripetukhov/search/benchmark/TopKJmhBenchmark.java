package de.yuripetukhov.search.benchmark;

import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.plugins.topk.heap.BoundedPriorityQueueTopKAlgorithm;
import de.yuripetukhov.search.plugins.topk.sort.FullSortTopKAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;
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
import org.openjdk.jmh.annotations.Warmup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 5, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Fork(2)
public class TopKJmhBenchmark {

    @Benchmark
    public List<ScoredDocument> selectTopK(TopKState state) {
        return state.algorithm.select(
                state.candidates,
                state.limit
        );
    }

    @State(Scope.Benchmark)
    public static class TopKState {

        private static final Map<String, Supplier<TopKAlgorithm>>
                ALGORITHMS = Map.of(
                "full-sort",
                FullSortTopKAlgorithm::new,
                "bounded-heap",
                BoundedPriorityQueueTopKAlgorithm::new
        );

        @Param({"full-sort", "bounded-heap"})
        public String algorithmId;

        @Param({"1000", "10000"})
        public int candidateCount;

        @Param({"10", "100"})
        public int limit;

        private TopKAlgorithm algorithm;
        private List<ScoredDocument> candidates;

        @Setup(Level.Trial)
        public void setUp() {
            Supplier<TopKAlgorithm> factory =
                    ALGORITHMS.get(algorithmId);

            if (factory == null) {
                throw new IllegalArgumentException(
                        "Unknown top-k algorithm: " + algorithmId
                );
            }

            algorithm = factory.get();
            candidates = createCandidates(candidateCount);
            verifyContract();
        }

        private void verifyContract() {
            List<ScoredDocument> expected =
                    new FullSortTopKAlgorithm().select(
                            candidates,
                            limit
                    );
            List<ScoredDocument> actual = algorithm.select(
                    candidates,
                    limit
            );

            if (!expected.equals(actual)) {
                throw new IllegalStateException(
                        "Top-k result mismatch for " + algorithmId
                );
            }
        }

        private static List<ScoredDocument> createCandidates(int count) {
            Random random = new Random(42L);
            List<ScoredDocument> result = new ArrayList<>(count);

            for (int index = 0; index < count; index++) {
                result.add(
                        new ScoredDocument(
                                "d" + index,
                                random.nextDouble() * 100.0
                        )
                );
            }

            return List.copyOf(result);
        }
    }
}
