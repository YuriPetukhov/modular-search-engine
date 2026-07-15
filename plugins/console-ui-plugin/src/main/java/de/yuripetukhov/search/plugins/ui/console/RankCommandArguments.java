package de.yuripetukhov.search.plugins.ui.console;

record RankCommandArguments(
        int limit,
        String query
) {

    static RankCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();

        int separatorIndex = normalized.indexOf(' ');

        if (separatorIndex <= 0
                || separatorIndex == normalized.length() - 1) {
            throw usage();
        }

        int limit;

        try {
            limit = Integer.parseInt(
                    normalized.substring(0, separatorIndex)
            );
        } catch (NumberFormatException exception) {
            throw usage();
        }

        if (limit <= 0) {
            throw usage();
        }

        String query = normalized
                .substring(separatorIndex + 1)
                .trim();

        if (query.isBlank()) {
            throw usage();
        }

        return new RankCommandArguments(limit, query);
    }

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: rank <positive-limit> <query>"
        );
    }
}
