package de.yuripetukhov.search.spi.similarity;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.similarity.DocumentSimilarityScore;

public interface DocumentSimilarityAlgorithm {

    DocumentSimilarityScore compare(Document first, Document second);
}
