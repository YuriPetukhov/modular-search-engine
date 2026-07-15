package de.yuripetukhov.search.plugins.pattern;

import de.yuripetukhov.search.api.pattern.MultiPatternSearchComparisonResponse;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchHit;
import de.yuripetukhov.search.api.pattern.MultiPatternSearchResponse;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.pattern.MultiPatternSearchService;
import de.yuripetukhov.search.spi.pattern.MultiPatternTextSearchAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class BasicMultiPatternSearchService implements MultiPatternSearchService {

    private static final int SNIPPET_CONTEXT = 80;

    private final SearchService searchService;
    private final Map<String, MultiPatternTextSearchAlgorithm> algorithms;
    private final String defaultAlgorithmId;

    BasicMultiPatternSearchService(
            SearchService searchService,
            Map<String, MultiPatternTextSearchAlgorithm> algorithms,
            String defaultAlgorithmId
    ) {
        this.searchService = Objects.requireNonNull(
                searchService,
                "Search service must not be null"
        );
        this.algorithms = Map.copyOf(Objects.requireNonNull(
                algorithms,
                "Multi-pattern search algorithms must not be null"
        ));
        this.defaultAlgorithmId = requireAlgorithmId(defaultAlgorithmId);

        if (this.algorithms.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one multi-pattern search algorithm is required"
            );
        }

        if (!this.algorithms.containsKey(this.defaultAlgorithmId)) {
            throw new IllegalArgumentException(
                    "Default multi-pattern search algorithm is not registered: "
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
    public MultiPatternSearchResponse search(
            List<String> patterns,
            String algorithmId,
            boolean caseSensitive,
            int limit
    ) {
        List<String> normalizedPatterns = requirePatterns(patterns);
        String selectedAlgorithmId = algorithmId == null
                || algorithmId.isBlank()
                ? defaultAlgorithmId
                : algorithmId.trim();
        MultiPatternTextSearchAlgorithm algorithm = algorithms.get(
                selectedAlgorithmId
        );

        if (algorithm == null) {
            throw new IllegalArgumentException(
                    "Unknown multi-pattern search algorithm: "
                            + selectedAlgorithmId
                            + ". Available: "
                            + algorithmIds()
            );
        }

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Multi-pattern search limit must be positive"
            );
        }

        List<Document> documents = searchService.documents();
        List<MultiPatternSearchHit> hits = new ArrayList<>();
        Set<String> matchedDocumentIds = new LinkedHashSet<>();
        int totalMatchCount = 0;
        long startNanos = System.nanoTime();

        for (Document document : documents) {
            Map<String, List<Integer>> matches = algorithm.findAll(
                    document.text(),
                    normalizedPatterns,
                    caseSensitive
            );
            boolean documentMatched = false;

            for (String pattern : normalizedPatterns) {
                List<Integer> positions = matches.getOrDefault(
                        pattern,
                        List.of()
                );

                if (!positions.isEmpty()) {
                    documentMatched = true;
                }

                totalMatchCount += positions.size();

                for (Integer position : positions) {
                    if (hits.size() >= limit) {
                        continue;
                    }

                    int startOffset = position;
                    int endOffset = position + pattern.length();
                    hits.add(new MultiPatternSearchHit(
                            document,
                            pattern,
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

            if (documentMatched) {
                matchedDocumentIds.add(document.id());
            }
        }

        long elapsedNanos = System.nanoTime() - startNanos;

        return new MultiPatternSearchResponse(
                normalizedPatterns,
                selectedAlgorithmId,
                caseSensitive,
                limit,
                documents.size(),
                matchedDocumentIds.size(),
                totalMatchCount,
                elapsedNanos,
                hits
        );
    }

    @Override
    public MultiPatternSearchComparisonResponse compare(
            List<String> patterns,
            boolean caseSensitive,
            int limit
    ) {
        List<String> normalizedPatterns = requirePatterns(patterns);
        List<MultiPatternSearchResponse> results = algorithmIds()
                .stream()
                .map(algorithmId -> search(
                        normalizedPatterns,
                        algorithmId,
                        caseSensitive,
                        limit
                ))
                .toList();

        return new MultiPatternSearchComparisonResponse(
                normalizedPatterns,
                caseSensitive,
                limit,
                results
        );
    }

    private List<String> requirePatterns(List<String> patterns) {
        if (patterns == null) {
            throw new IllegalArgumentException(
                    "At least one pattern is required"
            );
        }

        List<String> result = patterns.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(pattern -> !pattern.isBlank())
                .distinct()
                .toList();

        if (result.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one pattern is required"
            );
        }

        return result;
    }

    private String requireAlgorithmId(String algorithmId) {
        if (algorithmId == null || algorithmId.isBlank()) {
            throw new IllegalArgumentException(
                    "Multi-pattern search algorithm ID must not be blank"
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
