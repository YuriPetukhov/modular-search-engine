package de.yuripetukhov.search.plugins.ui.console;

record IndexCommandArguments(
        String documentId,
        String text
) {

    static IndexCommandArguments parse(String arguments) {
        String normalized = arguments.trim();
        int separatorIndex = normalized.indexOf(' ');

        if (separatorIndex < 1) {
            throw new IllegalArgumentException(
                    "Usage: index <document-id> <text>"
            );
        }

        String documentId = normalized
                .substring(0, separatorIndex)
                .trim();
        String text = normalized
                .substring(separatorIndex + 1)
                .trim();

        if (documentId.isEmpty() || text.isEmpty()) {
            throw new IllegalArgumentException(
                    "Usage: index <document-id> <text>"
            );
        }

        return new IndexCommandArguments(documentId, text);
    }
}
