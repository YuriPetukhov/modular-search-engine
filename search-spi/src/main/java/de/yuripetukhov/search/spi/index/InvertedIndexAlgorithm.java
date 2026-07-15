package de.yuripetukhov.search.spi.index;

import de.yuripetukhov.search.api.search.SearchMode;

import java.util.List;

public interface InvertedIndexAlgorithm {

    void putDocument(String documentId, List<String> terms);

    List<String> search(List<String> terms, SearchMode mode);

    long countMatches(List<String> terms, SearchMode mode);

    int documentCount();
}
