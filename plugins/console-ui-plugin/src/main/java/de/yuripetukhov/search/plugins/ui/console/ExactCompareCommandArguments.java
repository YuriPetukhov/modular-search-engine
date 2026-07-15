package de.yuripetukhov.search.plugins.ui.console;

record ExactCompareCommandArguments(
        int limit,
        boolean caseSensitive,
        String query
) {

    static ExactCompareCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 3);

        if (parts.length < 3) {
            throw usage();
        }

        int limit = positiveInteger(parts[0]);
        boolean caseSensitive = booleanValue(parts[1]);
        String query = parts[2].trim();

        if (query.isBlank()) {
            throw usage();
        }

        return new ExactCompareCommandArguments(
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
                "Usage: exact-compare <positive-limit> "
                        + "<case-sensitive:true|false> <phrase>"
        );
    }
}
