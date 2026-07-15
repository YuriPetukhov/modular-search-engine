package de.yuripetukhov.search.api.analysis;

import java.util.List;
import java.util.Objects;

public record TextAnalysisResult(
        String sourceText,
        List<String> tokens
) {

    public TextAnalysisResult {
        Objects.requireNonNull(sourceText, "Source text must not be null");
        Objects.requireNonNull(tokens, "Tokens must not be null");
        tokens = List.copyOf(tokens);
    }

    public int tokenCount() {
        return tokens.size();
    }
}
