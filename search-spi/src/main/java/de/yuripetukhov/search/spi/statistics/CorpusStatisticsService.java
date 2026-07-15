package de.yuripetukhov.search.spi.statistics;

import de.yuripetukhov.search.api.statistics.CorpusStatisticsComparisonResponse;
import de.yuripetukhov.search.api.statistics.CorpusStatisticsResponse;

import java.util.List;




public interface CorpusStatisticsService {

    List<String> algorithmIds();

    String defaultAlgorithmId();

    CorpusStatisticsResponse analyze(String algorithmId, int topTermLimit);

    CorpusStatisticsComparisonResponse compare(int topTermLimit);
}
