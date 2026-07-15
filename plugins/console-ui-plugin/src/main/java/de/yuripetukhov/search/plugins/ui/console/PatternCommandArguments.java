package de.yuripetukhov.search.plugins.ui.console;

import java.util.List;

record PatternCommandArguments(
        String algorithmId,
        int limit,
        boolean caseSensitive,
        List<String> patterns
) {

    static PatternCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();
        String[] parts = normalized.split("\\s+", 4);

        if (parts.length < 4) {
            throw usage();
        }

        int limit = positiveInteger(parts[1]);
        boolean caseSensitive = booleanValue(parts[2]);
        List<String> patterns = patterns(parts[3]);

        if (parts[0].isBlank() || patterns.isEmpty()) {
            throw usage();
        }

        return new PatternCommandArguments(
                parts[0].trim(),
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
                "Usage: pattern <algorithm-id> <positive-limit> "
                        + "<case-sensitive:true|false> <pattern1,pattern2,...>"
        );
    }
}
