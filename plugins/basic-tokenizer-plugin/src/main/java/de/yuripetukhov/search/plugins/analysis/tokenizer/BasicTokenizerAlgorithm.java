package de.yuripetukhov.search.plugins.analysis.tokenizer;

import de.yuripetukhov.search.spi.analysis.TokenizerAlgorithm;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class BasicTokenizerAlgorithm implements TokenizerAlgorithm {

    private static final String TOKEN_SEPARATOR = "[^\\p{L}\\p{N}]+";

    @Override
    public List<String> tokenize(String text) {
        Objects.requireNonNull(text, "Text must not be null");

        if (text.isBlank()) {
            return List.of();
        }

        return Arrays.stream(
                        text.toLowerCase(Locale.ROOT)
                                .split(TOKEN_SEPARATOR)
                )
                .filter(token -> !token.isBlank())
                .toList();
    }
}
