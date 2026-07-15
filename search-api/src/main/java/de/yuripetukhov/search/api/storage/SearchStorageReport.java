package de.yuripetukhov.search.api.storage;

public record SearchStorageReport(
        int documentCount,
        String location
) {

    public SearchStorageReport {
        if (documentCount < 0) {
            throw new IllegalArgumentException(
                    "Document count must not be negative"
            );
        }

        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException(
                    "Storage location must not be blank"
            );
        }

        location = location.trim();
    }
}
