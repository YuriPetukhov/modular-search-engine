package de.yuripetukhov.search.plugins.analysis.service;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.analysis.TokenizerAlgorithm;

import java.util.Objects;

final class BasicTextAnalysisService implements TextAnalysisService {

    private final TokenizerAlgorithm tokenizer;

    BasicTextAnalysisService(TokenizerAlgorithm tokenizer) {
        this.tokenizer = Objects.requireNonNull(
                tokenizer,
                "Tokenizer must not be null"
        );
    }

    @Override
    public TextAnalysisResult analyze(String text) {
        Objects.requireNonNull(text, "Text must not be null");

        return new TextAnalysisResult(
                text,
                tokenizer.tokenize(text)
        );
    }
}
