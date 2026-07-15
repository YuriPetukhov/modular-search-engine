package de.yuripetukhov.search.plugins.statistics;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsComparisonResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsAlgorithm;
import de.yuripetukhov.search.spi.statistics.CorpusStatisticsService;

import java.util.List;
import java.util.Map;
import java.util.Objects;

final class BasicCorpusStatisticsService implements CorpusStatisticsService {

    private final SearchService searchService;
    private final Map<String, CorpusStatisticsAlgorithm> algorithms;
    private final String defaultAlgorithmId;

    BasicCorpusStatisticsService(
            SearchService searchService,
            Map<String, CorpusStatisticsAlgorithm> algorithms,
            String defaultAlgorithmId
    ) {
        this.searchService = Objects.requireNonNull(
                searchService,
                "Search service must not be null"
        );
        this.algorithms = Map.copyOf(Objects.requireNonNull(
                algorithms,
                "Statistics algorithms must not be null"
        ));
        this.defaultAlgorithmId = requireAlgorithmId(defaultAlgorithmId);

        if (this.algorithms.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one corpus statistics algorithm is required"
            );
        }

        if (!this.algorithms.containsKey(this.defaultAlgorithmId)) {
            throw new IllegalArgumentException(
                    "Default corpus statistics algorithm is not registered: "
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
    public CorpusStatisticsResponse analyze(
            String algorithmId,
            int topTermLimit
    ) {
        String selectedAlgorithmId = algorithmId == null
                || algorithmId.isBlank()
                ? defaultAlgorithmId
                : algorithmId.trim();
        CorpusStatisticsAlgorithm algorithm = algorithms.get(
                selectedAlgorithmId
        );

        if (algorithm == null) {
            throw new IllegalArgumentException(
                    "Unknown corpus statistics algorithm: "
                            + selectedAlgorithmId
                            + ". Available: "
                            + algorithmIds()
            );
        }
        if (topTermLimit <= 0) {
            throw new IllegalArgumentException(
                    "Top term limit must be positive"
            );
        }

        List<Document> documents = searchService.documents();
        CorpusStatisticsResponse response = algorithm.analyze(
                documents,
                topTermLimit
        );

        if (!selectedAlgorithmId.equals(response.algorithmId())) {
            throw new IllegalStateException(
                    "Corpus statistics algorithm returned unexpected ID: "
                            + response.algorithmId()
            );
        }

        return response;
    }

    @Override
    public CorpusStatisticsComparisonResponse compare(int topTermLimit) {
        List<CorpusStatisticsResponse> results = algorithmIds()
                .stream()
                .map(algorithmId -> analyze(algorithmId, topTermLimit))
                .toList();

        return new CorpusStatisticsComparisonResponse(topTermLimit, results);
    }

    private String requireAlgorithmId(String algorithmId) {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Corpus statistics algorithm ID must not be blank"
            );
        }
        return algorithmId.trim();
    }
}
