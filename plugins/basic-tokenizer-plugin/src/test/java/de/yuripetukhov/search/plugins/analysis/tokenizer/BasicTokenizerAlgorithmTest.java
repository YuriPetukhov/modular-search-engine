package de.yuripetukhov.search.plugins.analysis.tokenizer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BasicTokenizerAlgorithmTest {

    @Test
    void tokenizesLowercaseAlphanumericTerms() {
        BasicTokenizerAlgorithm algorithm = new BasicTokenizerAlgorithm();

        assertEquals(
                List.of("hello", "world", "java17"),
                algorithm.tokenize("Hello, World! Java17")
        );
    }

    @Test
    void returnsEmptyListForBlankInput() {
        BasicTokenizerAlgorithm algorithm = new BasicTokenizerAlgorithm();

        assertEquals(List.of(), algorithm.tokenize("   "));
    }

    @Test
    void rejectsNullText() {
        BasicTokenizerAlgorithm algorithm = new BasicTokenizerAlgorithm();

        assertThrows(
                NullPointerException.class,
                () -> algorithm.tokenize(null)
        );
    }
}
