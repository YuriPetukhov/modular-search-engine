package de.yuripetukhov.search.spi.storage;

public final class SearchStorageException extends RuntimeException {

    public SearchStorageException(String message) {
        super(message);
    }

    public SearchStorageException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
