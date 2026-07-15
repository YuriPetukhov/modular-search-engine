package de.yuripetukhov.search.plugins.similarity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class TextTokens {

    private static final Pattern TOKEN_SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}]+");

    private TextTokens() {
    }

    static List<String> tokens(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        return Arrays.stream(TOKEN_SEPARATOR.split(
                        text.toLowerCase(Locale.ROOT)
                ))
                .map(String::trim)
                .filter(token -> !token.isBlank())
                .toList();
    }
}
