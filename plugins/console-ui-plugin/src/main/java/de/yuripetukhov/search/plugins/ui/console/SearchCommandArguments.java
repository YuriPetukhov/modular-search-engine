package de.yuripetukhov.search.plugins.ui.console;

import de.yuripetukhov.search.api.search.SearchMode;

record SearchCommandArguments(
        SearchMode mode,
        String query
) {

    static SearchCommandArguments parse(String arguments) {
        String normalized = arguments == null
                ? ""
                : arguments.trim();

        int separatorIndex = normalized.indexOf(' ');

        if (separatorIndex <= 0
                || separatorIndex == normalized.length() - 1) {
            throw new IllegalArgumentException(
                    "Usage: search <and|or> <query>"
            );
        }

        SearchMode mode = SearchMode.parse(
                normalized.substring(0, separatorIndex)
        );
        String query = normalized
                .substring(separatorIndex + 1)
                .trim();

        if (query.isBlank()) {
            throw new IllegalArgumentException(
                    "Usage: search <and|or> <query>"
            );
        }

        return new SearchCommandArguments(mode, query);
    }
}
