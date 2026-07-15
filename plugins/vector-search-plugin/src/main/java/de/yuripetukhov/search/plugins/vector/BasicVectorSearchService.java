package de.yuripetukhov.search.plugins.vector;

import de.yuripetukhov.search.api.vector.VectorSearchComparisonResponse;
import de.yuripetukhov.search.api.vector.VectorSearchResponse;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.vector.DocumentVectorSearchAlgorithm;
import de.yuripetukhov.search.spi.vector.VectorSearchService;

import java.util.List;
import java.util.Map;
import java.util.Objects;

final class BasicVectorSearchService implements VectorSearchService {

    private final SearchService searchService;
    private final Map<String, DocumentVectorSearchAlgorithm> algorithms;
    private final String defaultAlgorithmId;

    BasicVectorSearchService(
            SearchService searchService,
            Map<String, DocumentVectorSearchAlgorithm> algorithms,
            String defaultAlgorithmId
    ) {
        this.searchService = Objects.requireNonNull(
                searchService,
                "Search service must not be null"
        );
        this.algorithms = Map.copyOf(Objects.requireNonNull(
                algorithms,
                "Vector search algorithms must not be null"
        ));
        this.defaultAlgorithmId = normalize(defaultAlgorithmId);

        if (this.algorithms.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one vector search algorithm is required"
            );
        }
        if (!this.algorithms.containsKey(this.defaultAlgorithmId)) {
            throw new IllegalArgumentException(
                    "Default vector search algorithm is not registered: "
                            + this.defaultAlgorithmId
            );
        }
    }

    @Override
    public List<String> algorithmIds() {
        return List.copyOf(algorithms.keySet());
    }

    @Override
    public String defaultAlgorithmId() {
        return defaultAlgorithmId;
    }

    @Override
    public VectorSearchResponse search(
            String query,
            String algorithmId,
            int limit
    ) {
        String selectedAlgorithmId = algorithmId == null
                || algorithmId.isBlank()
                ? defaultAlgorithmId
                : normalize(algorithmId);

        DocumentVectorSearchAlgorithm algorithm = algorithms.get(
                selectedAlgorithmId
        );
        if (algorithm == null) {
            throw new IllegalArgumentException(
                    "Unknown vector search algorithm: "
                            + selectedAlgorithmId
            );
        }

        return algorithm.search(query, searchService.documents(), limit);
    }

    @Override
    public VectorSearchComparisonResponse compare(
            String query,
            int limit
    ) {
        List<VectorSearchResponse> results = algorithms.values()
                .stream()
                .map(algorithm -> algorithm.search(
                        query,
                        searchService.documents(),
                        limit
                ))
                .toList();

        return new VectorSearchComparisonResponse(query, limit, results);
    }

    private static String normalize(String algorithmId) {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Vector search algorithm ID must not be blank"
            );
        }
        return algorithmId.trim();
    }
}
