package de.yuripetukhov.search.spi.statistics;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;

import java.util.List;




public interface CorpusStatisticsAlgorithm {

    CorpusStatisticsResponse analyze(List<Document> documents, int topTermLimit);
}
