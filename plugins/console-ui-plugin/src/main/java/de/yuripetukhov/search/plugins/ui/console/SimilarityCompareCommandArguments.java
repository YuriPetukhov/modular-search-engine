package de.yuripetukhov.search.plugins.ui.console;

record SimilarityCompareCommandArguments(
        int limit,
        double minScore
) {

    static SimilarityCompareCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 2);

        if (parts.length < 2) {
            throw usage();
        }

        return new SimilarityCompareCommandArguments(
                positiveInteger(parts[0]),
                score(parts[1])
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

    private static double score(String value) {
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isNaN(parsed)
                    && !Double.isInfinite(parsed)
                    && parsed >= 0.0
                    && parsed <= 1.0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {

        }

        throw usage();
    }

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: similar-compare <positive-limit> <min-score:0..1>"
        );
    }
}
