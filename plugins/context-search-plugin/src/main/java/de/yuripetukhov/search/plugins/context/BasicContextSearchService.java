package de.yuripetukhov.search.plugins.context;

import de.yuripetukhov.search.api.context.ContextSearchComparisonResponse;
import de.yuripetukhov.search.api.context.ContextSearchHit;
import de.yuripetukhov.search.api.context.ContextSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.context.ContextSearchService;
import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

final class BasicContextSearchService implements ContextSearchService {

    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final SearchService searchService;
    private final Map<String, ExactTextSearchAlgorithm> algorithms;
    private final String defaultAlgorithmId;

    BasicContextSearchService(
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
                "Context search algorithms must not be null"
        ));
        this.defaultAlgorithmId = requireAlgorithmId(defaultAlgorithmId);

        if (this.algorithms.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one context search algorithm is required"
            );
        }

        if (!this.algorithms.containsKey(this.defaultAlgorithmId)) {
            throw new IllegalArgumentException(
                    "Default context search algorithm is not registered: "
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
    public ContextSearchResponse search(
            String query,
            String algorithmId,
            boolean caseSensitive,
            int contextWords,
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
                    "Unknown context search algorithm: "
                            + selectedAlgorithmId
                            + ". Available: "
                            + algorithmIds()
            );
        }

        if (contextWords <= 0) {
            throw new IllegalArgumentException(
                    "Context word count must be positive"
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Context search limit must be positive"
            );
        }

        List<Document> documents = searchService.documents();
        List<ContextSearchHit> hits = new ArrayList<>();
        Set<String> matchedDocumentIds = new LinkedHashSet<>();
        int totalMatchCount = 0;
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

            totalMatchCount += positions.size();

            for (Integer position : positions) {
                if (hits.size() >= limit) {
                    continue;
                }

                int startOffset = position;
                int endOffset = position + normalizedQuery.length();
                hits.add(hit(
                        document,
                        normalizedQuery,
                        startOffset,
                        endOffset,
                        contextWords
                ));
            }
        }

        long elapsedNanos = System.nanoTime() - startNanos;

        return new ContextSearchResponse(
                normalizedQuery,
                selectedAlgorithmId,
                caseSensitive,
                contextWords,
                limit,
                documents.size(),
                matchedDocumentIds.size(),
                totalMatchCount,
                elapsedNanos,
                hits
        );
    }

    @Override
    public ContextSearchComparisonResponse compare(
            String query,
            boolean caseSensitive,
            int contextWords,
            int limit
    ) {
        String normalizedQuery = requireQuery(query);
        List<ContextSearchResponse> results = algorithmIds()
                .stream()
                .map(algorithmId -> search(
                        normalizedQuery,
                        algorithmId,
                        caseSensitive,
                        contextWords,
                        limit
                ))
                .toList();

        return new ContextSearchComparisonResponse(
                normalizedQuery,
                caseSensitive,
                contextWords,
                limit,
                results
        );
    }

    private ContextSearchHit hit(
            Document document,
            String query,
            int startOffset,
            int endOffset,
            int contextWords
    ) {
        String left = lastWords(
                document.text().substring(0, startOffset),
                contextWords
        );
        String match = normalizeWhitespace(
                document.text().substring(startOffset, endOffset)
        );
        String right = firstWords(
                document.text().substring(endOffset),
                contextWords
        );
        String snippet = joinSnippet(left, match, right);

        return new ContextSearchHit(
                document,
                query,
                startOffset,
                endOffset,
                left,
                match,
                right,
                snippet
        );
    }

    private String lastWords(String text, int count) {
        List<String> words = words(text);
        int from = Math.max(0, words.size() - count);
        return String.join(" ", words.subList(from, words.size()));
    }

    private String firstWords(String text, int count) {
        List<String> words = words(text);
        int to = Math.min(count, words.size());
        return String.join(" ", words.subList(0, to));
    }

    private List<String> words(String text) {
        String normalized = normalizeWhitespace(text);

        if (normalized.isBlank()) {
            return List.of();
        }

        return Arrays.asList(normalized.split(" "));
    }

    private String normalizeWhitespace(String text) {
        return WHITESPACE.matcher(text).replaceAll(" ").trim();
    }

    private String joinSnippet(
            String left,
            String match,
            String right
    ) {
        StringBuilder builder = new StringBuilder();

        if (!left.isBlank()) {
            builder.append("…").append(left).append(' ');
        }

        builder.append(match);

        if (!right.isBlank()) {
            builder.append(' ').append(right).append("…");
        }

        return builder.toString();
    }

    private String requireQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Context search query must not be blank"
            );
        }

        return query.trim();
    }

    private String requireAlgorithmId(String algorithmId) {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Context search algorithm ID must not be blank"
            );
        }

        return algorithmId.trim();
    }
}
