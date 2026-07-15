package de.yuripetukhov.search.plugins.ui.console;

record ContextCommandArguments(
        String algorithmId,
        int limit,
        boolean caseSensitive,
        int contextWords,
        String query
) {

    static ContextCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 5);

        if (parts.length < 5) {
            throw usage();
        }

        int limit = positiveInteger(parts[1]);
        boolean caseSensitive = booleanValue(parts[2]);
        int contextWords = positiveInteger(parts[3]);
        String query = parts[4].trim();

        if (parts[0].isBlank() || query.isBlank()) {
            throw usage();
        }

        return new ContextCommandArguments(
                parts[0].trim(),
                limit,
                caseSensitive,
                contextWords,
                query
        );
    }

    private static int positiveInteger(String value) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed > 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {

        }

        throw usage();
    }

    private static boolean booleanValue(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }

        if ("false".equalsIgnoreCase(value)) {
            return false;
        }

        throw usage();
    }

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: context <algorithm-id> <positive-limit> "
                        + "<case-sensitive:true|false> "
                        + "<positive-context-words> <word-or-phrase>"
        );
    }
}
