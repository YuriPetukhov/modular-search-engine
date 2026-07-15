package de.yuripetukhov.search.core.query;

import de.yuripetukhov.search.api.analysis.TextAnalysisResult;
import de.yuripetukhov.search.api.ranking.ScoredDocument;
import de.yuripetukhov.search.api.search.RankedSearchHit;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.core.document.DocumentRepository;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;

import java.util.List;
import java.util.Objects;

public final class RankedSearchExecutor {

    private final TextAnalysisService textAnalysisService;
    private final TermStatisticsIndexAlgorithm statisticsIndex;
    private final RankingAlgorithm rankingAlgorithm;
    private final TopKAlgorithm topKAlgorithm;
    private final DocumentRepository documentRepository;

    public RankedSearchExecutor(
            TextAnalysisService textAnalysisService,
            TermStatisticsIndexAlgorithm statisticsIndex,
            RankingAlgorithm rankingAlgorithm,
            TopKAlgorithm topKAlgorithm,
            DocumentRepository documentRepository
    ) {
        this.textAnalysisService = Objects.requireNonNull(
                textAnalysisService,
                "Text analysis service must not be null"
        );
        this.statisticsIndex = Objects.requireNonNull(
                statisticsIndex,
                "Statistics index must not be null"
        );
        this.rankingAlgorithm = Objects.requireNonNull(
                rankingAlgorithm,
                "Ranking algorithm must not be null"
        );
        this.topKAlgorithm = Objects.requireNonNull(
                topKAlgorithm,
                "Top-k algorithm must not be null"
        );
        this.documentRepository = Objects.requireNonNull(
                documentRepository,
                "Document repository must not be null"
        );
    }

    public RankedSearchResponse search(
            String query,
            int limit
    ) {
        Objects.requireNonNull(
                query,
                "Query must not be null"
        );

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Top-k limit must be positive"
            );
        }

        TextAnalysisResult analysis =
                textAnalysisService.analyze(query);

        List<ScoredDocument> scoredCandidates =
                statisticsIndex
                        .candidateDocumentIds(
                                analysis.tokens()
                        )
                        .stream()
                        .map(documentId ->
                                new ScoredDocument(
                                        documentId,
                                        rankingAlgorithm.score(
                                                documentId,
                                                analysis.tokens(),
                                                statisticsIndex
                                        )
                                )
                        )
                        .filter(candidate ->
                                candidate.score() > 0.0)
                        .toList();

        List<RankedSearchHit> hits = topKAlgorithm
                .select(scoredCandidates, limit)
                .stream()
                .map(scored -> documentRepository
                        .findById(scored.documentId())
                        .map(document ->
                                new RankedSearchHit(
                                        document,
                                        scored.score()
                                )
                        )
                )
                .flatMap(java.util.Optional::stream)
                .toList();

        return new RankedSearchResponse(
                query,
                analysis.tokens(),
                limit,
                hits
        );
    }
}
