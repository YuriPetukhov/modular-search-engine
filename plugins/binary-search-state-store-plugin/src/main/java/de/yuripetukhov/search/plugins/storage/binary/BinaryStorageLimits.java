package de.yuripetukhov.search.plugins.storage.binary;

record BinaryStorageLimits(
        int maxDocuments,
        int maxTermsPerDocument,
        int maxStringBytes
) {

    static final int DEFAULT_MAX_DOCUMENTS = 10_000_000;
    static final int DEFAULT_MAX_TERMS_PER_DOCUMENT = 10_000_000;
    static final int DEFAULT_MAX_STRING_BYTES = 64 * 1024 * 1024;

    static BinaryStorageLimits defaults() {
        return new BinaryStorageLimits(
                DEFAULT_MAX_DOCUMENTS,
                DEFAULT_MAX_TERMS_PER_DOCUMENT,
                DEFAULT_MAX_STRING_BYTES
        );
    }

    BinaryStorageLimits {
        requirePositive(
                maxDocuments,
                "Maximum document count"
        );
        requirePositive(
                maxTermsPerDocument,
                "Maximum terms per document"
        );
        requirePositive(
                maxStringBytes,
                "Maximum string byte count"
        );
    }

    private static void requirePositive(
            int value,
            String fieldName
    ) {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be positive"
            );
        }
    }
}
