package de.yuripetukhov.search.spi.analysis;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;





public interface TextAnalysisService {

    TextAnalysisResult analyze(String text);
}
