package de.yuripetukhov.search.plugins.ui.console;

record VectorCommandArguments(
        String algorithmId,
        int limit,
        String query
) {

    static VectorCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 3);

        if (parts.length < 3 || parts[0].isBlank()) {
            throw usage();
        }

        int limit = positiveInteger(parts[1]);
        String query = parts[2].trim();
        if (query.isBlank()) {
            throw usage();
        }

        return new VectorCommandArguments(parts[0].trim(), limit, query);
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
                "Usage: vector <algorithm-id> <positive-limit> <query>"
        );
    }
}
