package de.yuripetukhov.search.plugins.vector;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.vector.VectorSearchHit;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import de.yuripetukhov.search.spi.vector.DocumentVectorSearchAlgorithm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class TfidfVectorSearchAlgorithm implements DocumentVectorSearchAlgorithm {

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
        Map<String, Integer> queryTerms = frequencies(query);
        Map<String, Integer> documentFrequencies = documentFrequencies(
                documents,
                queryTerms.keySet()
        );
        int documentCount = documents.size();

        Map<String, Double> queryVector = tfidf(
                queryTerms,
                documentFrequencies,
                documentCount
        );
        double queryNorm = norm(queryVector);
        List<VectorSearchHit> hits = new ArrayList<>();

        for (Document document : documents) {
            Map<String, Double> documentVector = tfidf(
                    frequencies(document.text()),
                    documentFrequencies,
                    documentCount
            );
            double score = VectorScores.cosine(
                    dot(queryVector, documentVector),
                    queryNorm,
                    norm(documentVector)
            );
            hits.add(VectorScores.hit(
                    document,
                    score,
                    "TF-IDF lexical vector cosine"
            ));
        }

        long elapsedNanos = System.nanoTime() - startNanos;
        return new VectorSearchResponse(
                query,
                VectorSearchAlgorithmIds.TF_IDF,
                limit,
                documents.size(),
                elapsedNanos,
                "Exact lexical vector baseline: TF-IDF weights + cosine similarity",
                VectorScores.topHits(hits, limit)
        );
    }

    private Map<String, Integer> documentFrequencies(
            List<Document> documents,
            Set<String> queryTerms
    ) {
        Map<String, Integer> result = new HashMap<>();

        for (Document document : documents) {
            Set<String> seen = new HashSet<>(VectorTokens.tokenize(
                    document.text()
            ));
            for (String term : seen) {
                result.merge(term, 1, Integer::sum);
            }
        }

        for (String queryTerm : queryTerms) {
            result.putIfAbsent(queryTerm, 0);
        }

        return result;
    }

    private Map<String, Integer> frequencies(String text) {
        Map<String, Integer> result = new HashMap<>();
        for (String token : VectorTokens.tokenize(text)) {
            result.merge(token, 1, Integer::sum);
        }
        return result;
    }

    private Map<String, Double> tfidf(
            Map<String, Integer> frequencies,
            Map<String, Integer> documentFrequencies,
            int documentCount
    ) {
        Map<String, Double> result = new HashMap<>();
        for (Map.Entry<String, Integer> entry : frequencies.entrySet()) {
            int df = documentFrequencies.getOrDefault(entry.getKey(), 0);
            double idf = Math.log(1.0 + ((double) documentCount + 1.0)
                    / ((double) df + 1.0));
            double tf = 1.0 + Math.log(entry.getValue());
            result.put(entry.getKey(), tf * idf);
        }
        return result;
    }

    private double dot(
            Map<String, Double> left,
            Map<String, Double> right
    ) {
        Map<String, Double> smaller = left.size() <= right.size()
                ? left
                : right;
        Map<String, Double> larger = smaller == left ? right : left;
        double result = 0.0;
        for (Map.Entry<String, Double> entry : smaller.entrySet()) {
            result += entry.getValue()
                    * larger.getOrDefault(entry.getKey(), 0.0);
        }
        return result;
    }

    private double norm(Map<String, Double> vector) {
        double result = 0.0;
        for (double value : vector.values()) {
            result += value * value;
        }
        return result;
    }
}
