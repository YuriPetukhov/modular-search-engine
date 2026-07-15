package de.yuripetukhov.search.spi.pattern;

import java.util.List;
import java.util.Map;

public interface MultiPatternTextSearchAlgorithm {

    Map<String, List<Integer>> findAll(
            String text,
            List<String> patterns,
            boolean caseSensitive
    );
}
