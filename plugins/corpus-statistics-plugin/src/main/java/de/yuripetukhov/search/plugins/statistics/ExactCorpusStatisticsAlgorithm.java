package de.yuripetukhov.search.plugins.statistics;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import de.yuripetukhov.search.api.statistics.CorpusTermStat;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsAlgorithm;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ExactCorpusStatisticsAlgorithm implements CorpusStatisticsAlgorithm {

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
        Map<String, Long> frequencies = new HashMap<>();
        long totalTokenCount = 0L;

        for (Document document : documents) {
            for (String token : CorpusTokens.tokenize(document.text())) {
                frequencies.merge(token, 1L, Long::sum);
                totalTokenCount++;
            }
        }

        List<CorpusTermStat> topTerms = frequencies.entrySet()
                .stream()
                .sorted(Comparator
                        .<Map.Entry<String, Long>>comparingLong(
                                Map.Entry::getValue
                        )
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(topTermLimit)
                .map(entry -> new CorpusTermStat(
                        entry.getKey(),
                        entry.getValue()
                ))
                .toList();

        long elapsedNanos = System.nanoTime() - startNanos;
        long memoryBytesApprox = approximateMemoryBytes(frequencies);

        return new CorpusStatisticsResponse(
                CorpusStatisticsAlgorithmIds.EXACT,
                documents.size(),
                totalTokenCount,
                frequencies.size(),
                topTermLimit,
                elapsedNanos,
                memoryBytesApprox,
                "exact HashMap term frequencies",
                topTerms
        );
    }

    private long approximateMemoryBytes(Map<String, Long> frequencies) {
        long result = 64L;
        for (String term : frequencies.keySet()) {
            result += 48L + (long) term.length() * Character.BYTES;
            result += Long.BYTES;
        }
        return result;
    }
}
