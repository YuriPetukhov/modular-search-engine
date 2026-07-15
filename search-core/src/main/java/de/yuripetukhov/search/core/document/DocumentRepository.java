package de.yuripetukhov.search.core.document;

import de.yuripetukhov.search.api.search.Document;
import de.yuripetukhov.search.api.storage.SearchStateSnapshot;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {

    void put(Document document, List<String> terms);

    Optional<Document> findById(String documentId);

    List<Document> findAll();

    SearchStateSnapshot snapshot();
}
