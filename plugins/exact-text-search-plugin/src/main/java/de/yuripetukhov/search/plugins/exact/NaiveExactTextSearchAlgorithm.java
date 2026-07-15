package de.yuripetukhov.search.plugins.exact;

import de.yuripetukhov.search.spi.exact.ExactTextSearchAlgorithm;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class NaiveExactTextSearchAlgorithm implements ExactTextSearchAlgorithm {

    @Override
    public List<Integer> findAll(
            String text,
            String pattern,
            boolean caseSensitive
    ) {
        Objects.requireNonNull(text, "Text must not be null");
        Objects.requireNonNull(pattern, "Pattern must not be null");

        if (pattern.isEmpty() || pattern.length() > text.length()) {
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
