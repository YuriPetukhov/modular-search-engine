package de.yuripetukhov.search.plugins.exact;

import de.yuripetukhov.search.api.exact.ExactSearchComparisonResponse;
import de.yuripetukhov.search.api.exact.ExactSearchHit;
import de.yuripetukhov.search.api.exact.ExactSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.exact.ExactSearchService;
import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class BasicExactSearchService implements ExactSearchService {

    private static final int SNIPPET_CONTEXT = 80;

    private final SearchService searchService;
    private final Map<String, ExactTextSearchAlgorithm> algorithms;
    private final String defaultAlgorithmId;

    BasicExactSearchService(
            SearchService searchService,
            Map<String, ExactTextSearchAlgorithm> algorithms,
            String defaultAlgorithmId
    ) {
        this.searchService = Objects.requireNonNull(
                searchService,
                "Search service must not be null"
        );
        this.algorithms = Map.copyOf(Objects.requireNonNull(
                algorithms,
                "Exact search algorithms must not be null"
        ));
        this.defaultAlgorithmId = requireAlgorithmId(defaultAlgorithmId);

        if (this.algorithms.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one exact search algorithm is required"
            );
        }

        if (!this.algorithms.containsKey(this.defaultAlgorithmId)) {
            throw new IllegalArgumentException(
                    "Default exact search algorithm is not registered: "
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
    public ExactSearchResponse search(
            String query,
            String algorithmId,
            boolean caseSensitive,
            int limit
    ) {
        String normalizedQuery = requireQuery(query);
        String selectedAlgorithmId = algorithmId == null
                || algorithmId.isBlank()
                ? defaultAlgorithmId
                : algorithmId.trim();
        ExactTextSearchAlgorithm algorithm = algorithms.get(
                selectedAlgorithmId
        );

        if (algorithm == null) {
            throw new IllegalArgumentException(
                    "Unknown exact search algorithm: "
                            + selectedAlgorithmId
                            + ". Available: "
                            + algorithmIds()
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Exact search limit must be positive"
            );
        }

        List<Document> documents = searchService.documents();
        List<ExactSearchHit> hits = new ArrayList<>();
        Set<String> matchedDocumentIds = new LinkedHashSet<>();
        long startNanos = System.nanoTime();

        for (Document document : documents) {
            List<Integer> positions = algorithm.findAll(
                    document.text(),
                    normalizedQuery,
                    caseSensitive
            );

            if (!positions.isEmpty()) {
                matchedDocumentIds.add(document.id());
            }

            for (Integer position : positions) {
                if (hits.size() >= limit) {
                    continue;
                }

                int startOffset = position;
                int endOffset = position + normalizedQuery.length();
                hits.add(new ExactSearchHit(
                        document,
                        startOffset,
                        endOffset,
                        snippet(
                                document.text(),
                                startOffset,
                                endOffset
                        )
                ));
            }
        }

        long elapsedNanos = System.nanoTime() - startNanos;

        return new ExactSearchResponse(
                normalizedQuery,
                selectedAlgorithmId,
                caseSensitive,
                limit,
                documents.size(),
                matchedDocumentIds.size(),
                elapsedNanos,
                hits
        );
    }

    @Override
    public ExactSearchComparisonResponse compare(
            String query,
            boolean caseSensitive,
            int limit
    ) {
        String normalizedQuery = requireQuery(query);
        List<ExactSearchResponse> results = algorithmIds()
                .stream()
                .map(algorithmId -> search(
                        normalizedQuery,
                        algorithmId,
                        caseSensitive,
                        limit
                ))
                .toList();

        return new ExactSearchComparisonResponse(
                normalizedQuery,
                caseSensitive,
                limit,
                results
        );
    }

    private String requireQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Exact search query must not be blank"
            );
        }

        return query.trim();
    }

    private String requireAlgorithmId(String algorithmId) {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Exact search algorithm ID must not be blank"
            );
        }

        return algorithmId.trim();
    }

    private String snippet(
            String text,
            int startOffset,
            int endOffset
    ) {
        int start = Math.max(0, startOffset - SNIPPET_CONTEXT);
        int end = Math.min(text.length(), endOffset + SNIPPET_CONTEXT);
        start = moveToWordStart(text, start);
        end = moveToWordEnd(text, end);

        String excerpt = text.substring(start, end)
                .replaceAll("\\s+", " ")
                .trim();

        return (start > 0 ? "…" : "")
                + excerpt
                + (end < text.length() ? "…" : "");
    }

    private int moveToWordStart(
            String text,
            int start
    ) {
        if (start <= 0 || start >= text.length()) {
            return start;
        }

        int boundary = text.indexOf(' ', start);
        return boundary < 0 ? start : boundary + 1;
    }

    private int moveToWordEnd(
            String text,
            int end
    ) {
        if (end >= text.length()) {
            return text.length();
        }

        int boundary = text.lastIndexOf(' ', end);
        return boundary <= 0 ? end : boundary;
    }
}
