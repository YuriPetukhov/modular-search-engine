package de.yuripetukhov.search.api.source;

public record SourceScanError(
        String sourceId,
        String itemReference,
        String message
) {

    public SourceScanError {
        sourceId = requireText(sourceId, "Source ID");
        itemReference = normalize(itemReference);
        message = requireText(message, "Error message");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static String requireText(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return value.trim();
    }
}
