package de.yuripetukhov.search.spi.exact;

import java.util.List;

public interface ExactTextSearchAlgorithm {

    List<Integer> findAll(
            String text,
            String pattern,
            boolean caseSensitive
    );
}
