package de.yuripetukhov.search.plugins.statistics;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import de.yuripetukhov.search.api.statistics.CorpusTermStat;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsAlgorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

final class SketchCorpusStatisticsAlgorithm implements CorpusStatisticsAlgorithm {

    private static final int HLL_PRECISION = 10;
    private static final int CMS_DEPTH = 5;
    private static final int CMS_WIDTH = 2048;

    @Override
    public CorpusStatisticsResponse analyze(
            List<Document> documents,
            int topTermLimit
    ) {
        if (topTermLimit <= 0) {
            throw new IllegalArgumentException(
                    "Top term limit must be positive"
            );
        }

        long startNanos = System.nanoTime();
        HyperLogLog uniqueTerms = new HyperLogLog(HLL_PRECISION);
        CountMinSketch counts = new CountMinSketch(CMS_DEPTH, CMS_WIDTH);
        HeavyHitterCandidates candidates = new HeavyHitterCandidates(
                Math.max(64, topTermLimit * 8)
        );
        long totalTokenCount = 0L;

        for (Document document : documents) {
            for (String token : CorpusTokens.tokenize(document.text())) {
                uniqueTerms.add(token);
                counts.add(token);
                candidates.add(token);
                totalTokenCount++;
            }
        }

        List<CorpusTermStat> topTerms = candidates.terms()
                .stream()
                .map(term -> new CorpusTermStat(term, counts.estimate(term)))
                .sorted(Comparator
                        .comparingLong(CorpusTermStat::count)
                        .reversed()
                        .thenComparing(CorpusTermStat::term))
                .limit(topTermLimit)
                .toList();

        long elapsedNanos = System.nanoTime() - startNanos;
        long memoryBytesApprox = uniqueTerms.memoryBytesApprox()
                + counts.memoryBytesApprox()
                + candidates.memoryBytesApprox();

        return new CorpusStatisticsResponse(
                CorpusStatisticsAlgorithmIds.SKETCH,
                documents.size(),
                totalTokenCount,
                uniqueTerms.estimate(),
                topTermLimit,
                elapsedNanos,
                memoryBytesApprox,
                "HyperLogLog unique estimate + "
                        + counts.description()
                        + " frequencies + bounded heavy-hitter candidates",
                topTerms
        );
    }

    private static final class HeavyHitterCandidates {

        private final int capacity;
        private final Map<String, Integer> counters = new HashMap<>();

        private HeavyHitterCandidates(int capacity) {
            this.capacity = capacity;
        }

        void add(String term) {
            Integer current = counters.get(term);
            if (current != null) {
                counters.put(term, current + 1);
                return;
            }

            if (counters.size() < capacity) {
                counters.put(term, 1);
                return;
            }

            Iterator<Map.Entry<String, Integer>> iterator =
                    counters.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Integer> entry = iterator.next();
                int next = entry.getValue() - 1;
                if (next <= 0) {
                    iterator.remove();
                } else {
                    entry.setValue(next);
                }
            }
        }

        List<String> terms() {
            return new ArrayList<>(counters.keySet());
        }

        long memoryBytesApprox() {
            long result = 64L;
            for (String term : counters.keySet()) {
                result += 48L + (long) term.length() * Character.BYTES;
                result += Integer.BYTES;
            }
            return result;
        }
    }
}
