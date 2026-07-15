package de.yuripetukhov.search.plugins.pattern;

import de.yuripetukhov.search.spi.pattern.MultiPatternTextSearchAlgorithm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class NaiveMultiPatternTextSearchAlgorithm
        implements MultiPatternTextSearchAlgorithm {

    @Override
    public Map<String, List<Integer>> findAll(
            String text,
            List<String> patterns,
            boolean caseSensitive
    ) {
        Objects.requireNonNull(text, "Text must not be null");
        Objects.requireNonNull(patterns, "Patterns must not be null");

        Map<String, List<Integer>> result = new LinkedHashMap<>();

        for (String rawPattern : patterns) {
            if (rawPattern == null || rawPattern.isBlank()) {
                continue;
            }

            String pattern = rawPattern.trim();
            result.put(pattern, findPattern(text, pattern, caseSensitive));
        }

        return result;
    }

    private List<Integer> findPattern(
            String text,
            String pattern,
            boolean caseSensitive
    ) {
        if (pattern.length() > text.length()) {
            return List.of();
        }

        List<Integer> matches = new ArrayList<>();
        int lastStart = text.length() - pattern.length();

        for (int start = 0; start <= lastStart; start++) {
            if (matchesAt(text, pattern, start, caseSensitive)) {
                matches.add(start);
            }
        }

        return matches;
    }

    private boolean matchesAt(
            String text,
            String pattern,
            int start,
            boolean caseSensitive
    ) {
        for (int index = 0; index < pattern.length(); index++) {
            if (!same(
                    text.charAt(start + index),
                    pattern.charAt(index),
                    caseSensitive
            )) {
                return false;
            }
        }

        return true;
    }

    private boolean same(
            char left,
            char right,
            boolean caseSensitive
    ) {
        if (caseSensitive) {
            return left == right;
        }

        return Character.toLowerCase(left) == Character.toLowerCase(right);
    }
}
