package de.yuripetukhov.search.plugins.ui.console;

record VectorCompareCommandArguments(
        int limit,
        String query
) {

    static VectorCompareCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 2);

        if (parts.length < 2) {
            throw usage();
        }

        int limit = positiveInteger(parts[0]);
        String query = parts[1].trim();
        if (query.isBlank()) {
            throw usage();
        }

        return new VectorCompareCommandArguments(limit, query);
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

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: vector-compare <positive-limit> <query>"
        );
    }
}
