package de.yuripetukhov.search.api.storage;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record SearchStateSnapshot(
        List<StoredDocumentSnapshot> documents
) {

    public SearchStateSnapshot {
        if (documents == null) {
            throw new IllegalArgumentException(
                    "Snapshot documents must not be null"
            );
        }

        documents = List.copyOf(documents);

        Set<String> documentIds = new HashSet<>();

        for (StoredDocumentSnapshot document : documents) {
            if (!documentIds.add(document.documentId())) {
                throw new IllegalArgumentException(
                        "Duplicate document ID in snapshot: "
                                + document.documentId()
                );
            }
        }
    }

    public static SearchStateSnapshot empty() {
        return new SearchStateSnapshot(List.of());
    }

    public int documentCount() {
        return documents.size();
    }
}
