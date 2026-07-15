package de.yuripetukhov.search.spi.search;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.storage.SearchStorageReport;

import java.util.List;

public interface SearchService {

    void index(Document document);

    BatchIndexingReport indexBatch(
            List<Document> documents,
            int parallelism
    );

    SearchResponse search(String query, SearchMode mode);

    RankedSearchResponse searchTopK(String query, int limit);

    List<Document> documents();

    SearchStorageReport save();
}
