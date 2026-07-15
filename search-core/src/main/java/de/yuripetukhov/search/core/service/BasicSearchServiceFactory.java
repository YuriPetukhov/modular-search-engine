package de.yuripetukhov.search.core.service;

import de.yuripetukhov.search.core.BasicSearchService;
import de.yuripetukhov.search.core.concurrency.SearchEngineAccess;
import de.yuripetukhov.search.core.document.DocumentRepository;
import de.yuripetukhov.search.core.document.InMemoryDocumentRepository;
import de.yuripetukhov.search.core.indexing.IndexingCoordinator;
import de.yuripetukhov.search.core.persistence.SearchStateManager;
import de.yuripetukhov.search.core.query.BooleanSearchExecutor;
import de.yuripetukhov.search.core.query.RankedSearchExecutor;
import de.yuripetukhov.search.spi.analysis.TextAnalysisService;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.indexing.BatchIndexingAlgorithm;
import de.yuripetukhov.search.spi.ranking.RankingAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TopKAlgorithm;
import de.yuripetukhov.search.spi.search.SearchService;
import de.yuripetukhov.search.spi.storage.SearchStateStore;

import java.util.Objects;

public final class BasicSearchServiceFactory {

    public SearchService create(
            TextAnalysisService textAnalysisService,
            BatchIndexingAlgorithm batchIndexingAlgorithm,
            InvertedIndexAlgorithm invertedIndex,
            TermStatisticsIndexAlgorithm statisticsIndex,
            RankingAlgorithm rankingAlgorithm,
            TopKAlgorithm topKAlgorithm,
            SearchStateStore stateStore,
            boolean loadOnStart,
            boolean autoSave
    ) {
        Objects.requireNonNull(
                textAnalysisService,
                "Text analysis service must not be null"
        );
        Objects.requireNonNull(
                batchIndexingAlgorithm,
                "Batch indexing algorithm must not be null"
        );
        Objects.requireNonNull(
                invertedIndex,
                "Inverted index must not be null"
        );
        Objects.requireNonNull(
                statisticsIndex,
                "Statistics index must not be null"
        );
        Objects.requireNonNull(
                rankingAlgorithm,
                "Ranking algorithm must not be null"
        );
        Objects.requireNonNull(
                topKAlgorithm,
                "Top-k algorithm must not be null"
        );
        Objects.requireNonNull(
                stateStore,
                "Search state store must not be null"
        );

        DocumentRepository documentRepository =
                new InMemoryDocumentRepository();

        SearchEngineAccess access =
                new SearchEngineAccess();

        SearchStateManager stateManager =
                new SearchStateManager(
                        stateStore,
                        documentRepository,
                        invertedIndex,
                        statisticsIndex
                );

        IndexingCoordinator indexingCoordinator =
                new IndexingCoordinator(
                        textAnalysisService,
                        batchIndexingAlgorithm,
                        invertedIndex,
                        statisticsIndex,
                        documentRepository,
                        stateManager,
                        autoSave
                );

        BooleanSearchExecutor booleanSearchExecutor =
                new BooleanSearchExecutor(
                        textAnalysisService,
                        invertedIndex,
                        documentRepository
                );

        RankedSearchExecutor rankedSearchExecutor =
                new RankedSearchExecutor(
                        textAnalysisService,
                        statisticsIndex,
                        rankingAlgorithm,
                        topKAlgorithm,
                        documentRepository
                );

        if (loadOnStart) {
            access.write(stateManager::restoreFromStore);
        }

        return new BasicSearchService(
                indexingCoordinator,
                booleanSearchExecutor,
                rankedSearchExecutor,
                documentRepository,
                stateManager,
                access
        );
    }
}
