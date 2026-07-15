package de.yuripetukhov.search.api.indexing;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record BatchAnalysisResult(
        List<AnalyzedDocumentSegment> segments,
        int requestedParallelism,
        int workerCount,
        long analysisNanos
) {

    public BatchAnalysisResult {
        Objects.requireNonNull(
                segments,
                "Analyzed segments must not be null"
        );

        if (requestedParallelism <= 0) {
            throw new IllegalArgumentException(
                    "Requested parallelism must be positive"
            );
        }

        if (workerCount < 0) {
            throw new IllegalArgumentException(
                    "Worker count must not be negative"
            );
        }

        if (analysisNanos < 0) {
            throw new IllegalArgumentException(
                    "Analysis time must not be negative"
            );
        }

        segments = segments.stream()
                .sorted(Comparator.comparingInt(
                        AnalyzedDocumentSegment::segmentNumber
                ))
                .toList();

        if (segments.size() != workerCount) {
            throw new IllegalArgumentException(
                    "Segment count must equal worker count"
            );
        }

        Set<Integer> segmentNumbers = new HashSet<>();

        for (AnalyzedDocumentSegment segment : segments) {
            if (!segmentNumbers.add(segment.segmentNumber())) {
                throw new IllegalArgumentException(
                        "Duplicate segment number: "
                                + segment.segmentNumber()
                );
            }
        }
    }

    public int documentCount() {
        return segments.stream()
                .mapToInt(
                        AnalyzedDocumentSegment::documentCount
                )
                .sum();
    }

    public static BatchAnalysisResult empty(
            int requestedParallelism
    ) {
        return new BatchAnalysisResult(
                List.of(),
                requestedParallelism,
                0,
                0L
        );
    }
}
