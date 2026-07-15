package de.yuripetukhov.search.spi.indexing;

public final class BatchIndexingException extends RuntimeException {

    public BatchIndexingException(String message) {
        super(message);
    }

    public BatchIndexingException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
