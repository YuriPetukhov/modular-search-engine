package de.yuripetukhov.search.spi.analysis;

import java.util.List;

public interface TokenizerAlgorithm {

    List<String> tokenize(String text);
}
