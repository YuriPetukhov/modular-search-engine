package de.yuripetukhov.search.plugins.ui.console;

record CorpusStatisticsCommandArguments(
        String algorithmId,
        int topTerms
) {

    static CorpusStatisticsCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 2);

        if (parts.length < 2 || parts[0].isBlank()) {
            throw usage();
        }

        return new CorpusStatisticsCommandArguments(
                parts[0].trim(),
                positiveInteger(parts[1])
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

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: stats <algorithm-id> <positive-top-terms>"
        );
    }
}
