package de.yuripetukhov.search.spi.indexing;

import de.yuripetukhov.search.api.indexing.BatchAnalysisResult;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;

import java.util.List;





public interface BatchIndexingAlgorithm {

    BatchAnalysisResult buildSegments(
            List<Document> documents,
            TextAnalysisService textAnalysisService,
            int parallelism
    );
}
