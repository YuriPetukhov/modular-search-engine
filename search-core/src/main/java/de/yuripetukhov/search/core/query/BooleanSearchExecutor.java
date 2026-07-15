package de.yuripetukhov.search.core.query;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.search.SearchHit;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.core.document.DocumentRepository;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;

import java.util.List;
import java.util.Objects;

public final class BooleanSearchExecutor {

    private final TextAnalysisService textAnalysisService;
    private final InvertedIndexAlgorithm invertedIndex;
    private final DocumentRepository documentRepository;

    public BooleanSearchExecutor(
            TextAnalysisService textAnalysisService,
            InvertedIndexAlgorithm invertedIndex,
            DocumentRepository documentRepository
    ) {
        this.textAnalysisService = Objects.requireNonNull(
                textAnalysisService,
                "Text analysis service must not be null"
        );
        this.invertedIndex = Objects.requireNonNull(
                invertedIndex,
                "Inverted index must not be null"
        );
        this.documentRepository = Objects.requireNonNull(
                documentRepository,
                "Document repository must not be null"
        );
    }

    public SearchResponse search(
            String query,
            SearchMode mode
    ) {
        Objects.requireNonNull(
                query,
                "Query must not be null"
        );
        Objects.requireNonNull(
                mode,
                "Search mode must not be null"
        );

        TextAnalysisResult analysis =
                textAnalysisService.analyze(query);

        List<SearchHit> hits = invertedIndex
                .search(analysis.tokens(), mode)
                .stream()
                .map(documentRepository::findById)
                .flatMap(java.util.Optional::stream)
                .map(SearchHit::new)
                .toList();

        return new SearchResponse(
                query,
                mode,
                analysis.tokens(),
                hits
        );
    }
}
