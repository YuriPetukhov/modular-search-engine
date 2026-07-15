package de.yuripetukhov.search.plugins.ui.console;

record CorpusStatisticsCompareCommandArguments(int topTerms) {

    static CorpusStatisticsCompareCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();

        if (normalized.isBlank()) {
            throw usage();
        }

        return new CorpusStatisticsCompareCommandArguments(
                positiveInteger(normalized)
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
                "Usage: stats-compare <positive-top-terms>"
        );
    }
}
