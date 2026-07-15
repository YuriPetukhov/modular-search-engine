package de.yuripetukhov.search.plugins.ui.console;

record ExactCommandArguments(
        String algorithmId,
        int limit,
        boolean caseSensitive,
        String query
) {

    static ExactCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 4);

        if (parts.length < 4) {
            throw usage();
        }

        int limit = positiveInteger(parts[1]);
        boolean caseSensitive = booleanValue(parts[2]);
        String query = parts[3].trim();

        if (parts[0].isBlank() || query.isBlank()) {
            throw usage();
        }

        return new ExactCommandArguments(
                parts[0].trim(),
                limit,
                caseSensitive,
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
                "Usage: exact <algorithm-id> <positive-limit> "
                        + "<case-sensitive:true|false> <phrase>"
        );
    }
}
