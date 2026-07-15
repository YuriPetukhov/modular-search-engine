package de.yuripetukhov.search.plugins.analysis.service;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.spi.analysis.TokenizerAlgorithm;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BasicTextAnalysisServiceTest {

    @Test
    void analyzeReturnsTokensFromTokenizer() {
        TokenizerAlgorithm tokenizer = text -> List.of("search", "engine");
        BasicTextAnalysisService service =
                new BasicTextAnalysisService(tokenizer);

        TextAnalysisResult result = service.analyze("Search Engine");

        assertEquals("Search Engine", result.sourceText());
        assertEquals(List.of("search", "engine"), result.tokens());
    }
}
