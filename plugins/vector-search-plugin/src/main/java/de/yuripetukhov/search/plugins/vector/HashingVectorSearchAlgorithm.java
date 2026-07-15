package de.yuripetukhov.search.plugins.vector;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.vector.VectorSearchHit;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import de.yuripetukhov.search.spi.vector.DocumentVectorSearchAlgorithm;

import java.util.ArrayList;
import java.util.List;

final class HashingVectorSearchAlgorithm implements DocumentVectorSearchAlgorithm {

    private static final int DIMENSIONS = 256;

    @Override
    public VectorSearchResponse search(
            String query,
            List<Document> documents,
            int limit
    ) {
        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Vector search limit must be positive"
            );
        }

        long startNanos = System.nanoTime();
        double[] queryVector = vectorize(query);
        double queryNorm = norm(queryVector);
        List<VectorSearchHit> hits = new ArrayList<>();

        for (Document document : documents) {
            double[] documentVector = vectorize(document.text());
            double score = VectorScores.cosine(
                    dot(queryVector, documentVector),
                    queryNorm,
                    norm(documentVector)
            );
            hits.add(VectorScores.hit(
                    document,
                    score,
                    "hashed lexical vector cosine, dimensions=" + DIMENSIONS
            ));
        }

        long elapsedNanos = System.nanoTime() - startNanos;
        return new VectorSearchResponse(
                query,
                VectorSearchAlgorithmIds.HASHING,
                limit,
                documents.size(),
                elapsedNanos,
                "Local vector retrieval baseline: hashing trick over tokens + cosine similarity",
                VectorScores.topHits(hits, limit)
        );
    }

    private double[] vectorize(String text) {
        double[] result = new double[DIMENSIONS];
        for (String token : VectorTokens.tokenize(text)) {
            long hash = Hashing.hash64(token, 0x9e3779b97f4a7c15L);
            int index = (int) (Math.floorMod(hash, DIMENSIONS));
            double sign = (hash & 1L) == 0L ? 1.0 : -1.0;
            result[index] += sign;
        }
        return result;
    }

    private double dot(double[] left, double[] right) {
        double result = 0.0;
        for (int index = 0; index < left.length; index++) {
            result += left[index] * right[index];
        }
        return result;
    }

    private double norm(double[] vector) {
        double result = 0.0;
        for (double value : vector) {
            result += value * value;
        }
        return result;
    }
}
