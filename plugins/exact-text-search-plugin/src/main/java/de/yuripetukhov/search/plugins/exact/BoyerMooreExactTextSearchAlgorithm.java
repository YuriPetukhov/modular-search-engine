package de.yuripetukhov.search.plugins.exact;

import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class BoyerMooreExactTextSearchAlgorithm
        implements ExactTextSearchAlgorithm {

    @Override
    public List<Integer> findAll(
            String text,
            String pattern,
            boolean caseSensitive
    ) {
        Objects.requireNonNull(text, "Text must not be null");
        Objects.requireNonNull(pattern, "Pattern must not be null");

        int patternLength = pattern.length();

        if (patternLength == 0 || patternLength > text.length()) {
            return List.of();
        }

        Map<Character, Integer> lastOccurrence = lastOccurrenceTable(
                pattern,
                caseSensitive
        );
        List<Integer> matches = new ArrayList<>();
        int start = 0;
        int lastStart = text.length() - patternLength;

        while (start <= lastStart) {
            int patternIndex = patternLength - 1;

            while (patternIndex >= 0 && same(
                    text.charAt(start + patternIndex),
                    pattern.charAt(patternIndex),
                    caseSensitive
            )) {
                patternIndex--;
            }

            if (patternIndex < 0) {
                matches.add(start);
                start++;
                continue;
            }

            char mismatched = normalize(
                    text.charAt(start + patternIndex),
                    caseSensitive
            );
            int last = lastOccurrence.getOrDefault(mismatched, -1);
            start += Math.max(1, patternIndex - last);
        }

        return matches;
    }

    private Map<Character, Integer> lastOccurrenceTable(
            String pattern,
            boolean caseSensitive
    ) {
        Map<Character, Integer> result = new HashMap<>();

        for (int index = 0; index < pattern.length(); index++) {
            result.put(
                    normalize(pattern.charAt(index), caseSensitive),
                    index
            );
        }

        return result;
    }

    private boolean same(
            char left,
            char right,
            boolean caseSensitive
    ) {
        return normalize(left, caseSensitive)
                == normalize(right, caseSensitive);
    }

    private char normalize(
            char value,
            boolean caseSensitive
    ) {
        return caseSensitive
                ? value
                : Character.toLowerCase(value);
    }
}
