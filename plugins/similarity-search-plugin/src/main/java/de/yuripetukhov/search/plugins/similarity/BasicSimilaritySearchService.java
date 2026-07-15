package de.yuripetukhov.search.plugins.similarity;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.similarity.DocumentSimilarityScore;
import de.yuripetukhov.search.api.similarity.SimilarDocumentHit;
import de.yuripetukhov.search.api.similarity.SimilaritySearchComparisonResponse;
import de.yuripetukhov.search.api.similarity.SimilaritySearchResponse;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.similarity.DocumentSimilarityAlgorithm;
import de.yuripetukhov.search.spi.similarity.SimilaritySearchService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class BasicSimilaritySearchService implements SimilaritySearchService {

    private final SearchService searchService;
    private final Map<String, DocumentSimilarityAlgorithm> algorithms;
    private final String defaultAlgorithmId;

    BasicSimilaritySearchService(
            SearchService searchService,
            Map<String, DocumentSimilarityAlgorithm> algorithms,
            String defaultAlgorithmId
    ) {
        this.searchService = Objects.requireNonNull(
                searchService,
                "Search service must not be null"
        );
        this.algorithms = Map.copyOf(Objects.requireNonNull(
                algorithms,
                "Similarity algorithms must not be null"
        ));
        this.defaultAlgorithmId = requireAlgorithmId(defaultAlgorithmId);

        if (this.algorithms.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one similarity algorithm is required"
            );
        }

        if (!this.algorithms.containsKey(this.defaultAlgorithmId)) {
            throw new IllegalArgumentException(
                    "Default similarity algorithm is not registered: "
                            + this.defaultAlgorithmId
            );
        }
    }

    @Override
    public List<String> algorithmIds() {
        return algorithms.keySet()
                .stream()
                .sorted()
                .toList();
    }

    @Override
    public String defaultAlgorithmId() {
        return defaultAlgorithmId;
    }

    @Override
    public SimilaritySearchResponse search(
            String algorithmId,
            double minScore,
            int limit
    ) {
        String selectedAlgorithmId = algorithmId == null
                || algorithmId.isBlank()
                ? defaultAlgorithmId
                : algorithmId.trim();
        DocumentSimilarityAlgorithm algorithm = algorithms.get(
                selectedAlgorithmId
        );

        if (algorithm == null) {
            throw new IllegalArgumentException(
                    "Unknown similarity algorithm: "
                            + selectedAlgorithmId
                            + ". Available: "
                            + algorithmIds()
            );
        }

        if (Double.isNaN(minScore) || Double.isInfinite(minScore)
                || minScore < 0.0 || minScore > 1.0) {
            throw new IllegalArgumentException(
                    "Minimum similarity score must be from 0.0 to 1.0"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Similarity search limit must be positive"
            );
        }

        List<Document> documents = searchService.documents();
        List<SimilarDocumentHit> matches = new ArrayList<>();
        int comparedPairCount = 0;
        long startNanos = System.nanoTime();

        for (int left = 0; left < documents.size(); left++) {
            for (int right = left + 1; right < documents.size(); right++) {
                comparedPairCount++;
                DocumentSimilarityScore score = algorithm.compare(
                        documents.get(left),
                        documents.get(right)
                );

                if (score.score() >= minScore) {
                    matches.add(new SimilarDocumentHit(
                            documents.get(left),
                            documents.get(right),
                            score.score(),
                            score.metric()
                    ));
                }
            }
        }

        matches.sort(Comparator
                .comparingDouble(SimilarDocumentHit::score)
                .reversed()
                .thenComparing(hit -> hit.firstDocument().id())
                .thenComparing(hit -> hit.secondDocument().id()));

        int matchedPairCount = matches.size();
        List<SimilarDocumentHit> hits = matches.stream()
                .limit(limit)
                .toList();
        long elapsedNanos = System.nanoTime() - startNanos;

        return new SimilaritySearchResponse(
                selectedAlgorithmId,
                minScore,
                limit,
                documents.size(),
                comparedPairCount,
                matchedPairCount,
                elapsedNanos,
                hits
        );
    }

    @Override
    public SimilaritySearchComparisonResponse compare(
            double minScore,
            int limit
    ) {
        List<SimilaritySearchResponse> results = algorithmIds()
                .stream()
                .map(algorithmId -> search(
                        algorithmId,
                        minScore,
                        limit
                ))
                .toList();

        return new SimilaritySearchComparisonResponse(
                minScore,
                limit,
                results
        );
    }

    private String requireAlgorithmId(String algorithmId) {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Similarity algorithm ID must not be blank"
            );
        }

        return algorithmId.trim();
    }
}
