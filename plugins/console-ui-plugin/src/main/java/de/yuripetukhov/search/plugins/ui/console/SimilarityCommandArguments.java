package de.yuripetukhov.search.plugins.ui.console;

record SimilarityCommandArguments(
        String algorithmId,
        int limit,
        double minScore
) {

    static SimilarityCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 3);

        if (parts.length < 3) {
            throw usage();
        }

        int limit = positiveInteger(parts[1]);
        double minScore = score(parts[2]);

        if (parts[0].isBlank()) {
            throw usage();
        }

        return new SimilarityCommandArguments(
                parts[0].trim(),
                limit,
                minScore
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
                "Usage: similar <algorithm-id> <positive-limit> "
                        + "<min-score:0..1>"
        );
    }
}
