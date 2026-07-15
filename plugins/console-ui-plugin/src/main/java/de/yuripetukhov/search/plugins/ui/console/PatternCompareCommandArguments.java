package de.yuripetukhov.search.plugins.ui.console;

import java.util.List;

record PatternCompareCommandArguments(
        int limit,
        boolean caseSensitive,
        List<String> patterns
) {

    static PatternCompareCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 3);

        if (parts.length < 3) {
            throw usage();
        }

        int limit = positiveInteger(parts[0]);
        boolean caseSensitive = booleanValue(parts[1]);
        List<String> patterns = patterns(parts[2]);

        if (patterns.isEmpty()) {
            throw usage();
        }

        return new PatternCompareCommandArguments(
                limit,
                caseSensitive,
                patterns
        );
    }

    private static List<String> patterns(String value) {
        return List.of(value.split(","))
                .stream()
                .map(String::trim)
                .filter(pattern -> !pattern.isBlank())
                .distinct()
                .toList();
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
                "Usage: pattern-compare <positive-limit> "
                        + "<case-sensitive:true|false> <pattern1,pattern2,...>"
        );
    }
}
