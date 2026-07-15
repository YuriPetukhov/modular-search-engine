package de.yuripetukhov.search.plugins.ui.console;

record ContextCompareCommandArguments(
        int limit,
        boolean caseSensitive,
        int contextWords,
        String query
) {

    static ContextCompareCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 4);

        if (parts.length < 4) {
            throw usage();
        }

        int limit = positiveInteger(parts[0]);
        boolean caseSensitive = booleanValue(parts[1]);
        int contextWords = positiveInteger(parts[2]);
        String query = parts[3].trim();

        if (query.isBlank()) {
            throw usage();
        }

        return new ContextCompareCommandArguments(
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
                "Usage: context-compare <positive-limit> "
                        + "<case-sensitive:true|false> "
                        + "<positive-context-words> <word-or-phrase>"
        );
    }
}
