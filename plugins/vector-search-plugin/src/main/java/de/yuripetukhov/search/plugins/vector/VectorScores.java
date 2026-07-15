package de.yuripetukhov.search.plugins.vector;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.vector.VectorSearchHit;

import java.util.Comparator;
import java.util.List;

final class VectorScores {

    private VectorScores() {
    }

    static List<VectorSearchHit> topHits(
            List<VectorSearchHit> hits,
            int limit
    ) {
        return hits.stream()
                .filter(hit -> hit.score() > 0.0)
                .sorted(Comparator
                        .comparingDouble(VectorSearchHit::score)
                        .reversed()
                        .thenComparing(hit -> hit.document().id()))
                .limit(limit)
                .toList();
    }

    static double cosine(double dotProduct, double leftNorm, double rightNorm) {
        if (leftNorm == 0.0 || rightNorm == 0.0 || dotProduct <= 0.0) {
            return 0.0;
        }
        return dotProduct / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    static VectorSearchHit hit(
            Document document,
            double score,
            String explanation
    ) {
        return new VectorSearchHit(document, clamp(score), explanation);
    }

    private static double clamp(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }
}
