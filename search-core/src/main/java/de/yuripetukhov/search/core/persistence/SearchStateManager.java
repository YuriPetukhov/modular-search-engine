package de.yuripetukhov.search.core.persistence;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.SearchStorageReport;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;
import de.yuripetukhov.search.core.document.DocumentRepository;
import de.yuripetukhov.search.spi.index.InvertedIndexAlgorithm;
import de.yuripetukhov.search.spi.ranking.TermStatisticsIndexAlgorithm;
import de.yuripetukhov.search.spi.storage.SearchStateStore;

import java.net.URI;
import java.util.List;
import java.util.Objects;

public final class SearchStateManager {

    private final SearchStateStore stateStore;
    private final DocumentRepository documentRepository;
    private final InvertedIndexAlgorithm invertedIndex;
    private final TermStatisticsIndexAlgorithm statisticsIndex;

    public SearchStateManager(
            SearchStateStore stateStore,
            DocumentRepository documentRepository,
            InvertedIndexAlgorithm invertedIndex,
            TermStatisticsIndexAlgorithm statisticsIndex
    ) {
        this.stateStore = Objects.requireNonNull(
                stateStore,
                "Search state store must not be null"
        );
        this.documentRepository = Objects.requireNonNull(
                documentRepository,
                "Document repository must not be null"
        );
        this.invertedIndex = Objects.requireNonNull(
                invertedIndex,
                "Inverted index must not be null"
        );
        this.statisticsIndex = Objects.requireNonNull(
                statisticsIndex,
                "Statistics index must not be null"
        );
    }

    public SearchStorageReport save() {
        SearchStateSnapshot snapshot =
                documentRepository.snapshot();

        stateStore.save(snapshot);

        return new SearchStorageReport(
                snapshot.documentCount(),
                stateStore.location()
        );
    }

    public void restoreFromStore() {
        restore(stateStore.load());
    }

    public void restore(SearchStateSnapshot snapshot) {
        Objects.requireNonNull(
                snapshot,
                "Search state snapshot must not be null"
        );

        for (StoredDocumentSnapshot stored :
                snapshot.documents()) {

            Document document = new Document(
                    stored.documentId(),
                    stored.text(),
                    stored.title(),
                    stored.uri().isBlank()
                            ? null
                            : URI.create(stored.uri())
            );
            List<String> terms = List.copyOf(
                    stored.terms()
            );

            invertedIndex.putDocument(
                    document.id(),
                    terms
            );
            statisticsIndex.putDocument(
                    document.id(),
                    terms
            );
            documentRepository.put(document, terms);
        }
    }
}
