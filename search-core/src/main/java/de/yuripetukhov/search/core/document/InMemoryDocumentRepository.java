package de.yuripetukhov.search.core.document;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class InMemoryDocumentRepository
        implements DocumentRepository {

    private final Map<String, Document> documentsById =
            new LinkedHashMap<>();

    private final Map<String, List<String>> termsByDocumentId =
            new LinkedHashMap<>();

    @Override
    public void put(
            Document document,
            List<String> terms
    ) {
        Objects.requireNonNull(
                document,
                "Document must not be null"
        );
        Objects.requireNonNull(
                terms,
                "Document terms must not be null"
        );

        List<String> normalizedTerms = List.copyOf(terms);

        documentsById.put(document.id(), document);
        termsByDocumentId.put(
                document.id(),
                normalizedTerms
        );
    }

    @Override
    public Optional<Document> findById(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                documentsById.get(documentId.trim())
        );
    }

    @Override
    public List<Document> findAll() {
        return List.copyOf(documentsById.values());
    }

    @Override
    public SearchStateSnapshot snapshot() {
        List<StoredDocumentSnapshot> documents =
                documentsById.values()
                        .stream()
                        .map(document ->
                                new StoredDocumentSnapshot(
                                        document.id(),
                                        document.text(),
                                        document.title(),
                                        document.uri() == null
                                                ? ""
                                                : document.uri().toString(),
                                        termsByDocumentId.get(
                                                document.id()
                                        )
                                )
                        )
                        .toList();

        return new SearchStateSnapshot(documents);
    }
}
