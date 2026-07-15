package de.yuripetukhov.search.core;

import de.yuripetukhov.search.api.indexing.BatchIndexingReport;
import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.search.RankedSearchResponse;
import de.yuripetukhov.search.api.search.SearchMode;
import de.yuripetukhov.search.api.search.SearchResponse;
import de.yuripetukhov.search.api.storage.SearchStorageReport;
import de.yuripetukhov.search.core.concurrency.SearchEngineAccess;
import de.yuripetukhov.search.core.document.DocumentRepository;
import de.yuripetukhov.search.core.indexing.IndexingCoordinator;
import de.yuripetukhov.search.core.persistence.SearchStateManager;
import de.yuripetukhov.search.core.query.BooleanSearchExecutor;
import de.yuripetukhov.search.core.query.RankedSearchExecutor;
import de.yuripetukhov.search.spi.search.SearchService;

import java.util.List;
import java.util.Objects;

public final class BasicSearchService implements SearchService {

    private final IndexingCoordinator indexingCoordinator;
    private final BooleanSearchExecutor booleanSearchExecutor;
    private final RankedSearchExecutor rankedSearchExecutor;
    private final DocumentRepository documentRepository;
    private final SearchStateManager stateManager;
    private final SearchEngineAccess access;

    public BasicSearchService(
            IndexingCoordinator indexingCoordinator,
            BooleanSearchExecutor booleanSearchExecutor,
            RankedSearchExecutor rankedSearchExecutor,
            DocumentRepository documentRepository,
            SearchStateManager stateManager,
            SearchEngineAccess access
    ) {
        this.indexingCoordinator = Objects.requireNonNull(
                indexingCoordinator,
                "Indexing coordinator must not be null"
        );
        this.booleanSearchExecutor = Objects.requireNonNull(
                booleanSearchExecutor,
                "Boolean search executor must not be null"
        );
        this.rankedSearchExecutor = Objects.requireNonNull(
                rankedSearchExecutor,
                "Ranked search executor must not be null"
        );
        this.documentRepository = Objects.requireNonNull(
                documentRepository,
                "Document repository must not be null"
        );
        this.stateManager = Objects.requireNonNull(
                stateManager,
                "Search state manager must not be null"
        );
        this.access = Objects.requireNonNull(
                access,
                "Search engine access must not be null"
        );
    }

    @Override
    public void index(Document document) {
        Objects.requireNonNull(
                document,
                "Document must not be null"
        );

        access.write(() -> indexingCoordinator.index(
                List.of(document),
                1
        ));
    }

    @Override
    public BatchIndexingReport indexBatch(
            List<Document> documents,
            int parallelism
    ) {
        return access.write(() -> indexingCoordinator.index(
                documents,
                parallelism
        ));
    }

    @Override
    public SearchResponse search(
            String query,
            SearchMode mode
    ) {
        return access.read(() ->
                booleanSearchExecutor.search(query, mode)
        );
    }

    @Override
    public RankedSearchResponse searchTopK(
            String query,
            int limit
    ) {
        return access.read(() ->
                rankedSearchExecutor.search(query, limit)
        );
    }

    @Override
    public List<Document> documents() {
        return access.read(documentRepository::findAll);
    }

    @Override
    public SearchStorageReport save() {


        return access.write(stateManager::save);
    }
}
