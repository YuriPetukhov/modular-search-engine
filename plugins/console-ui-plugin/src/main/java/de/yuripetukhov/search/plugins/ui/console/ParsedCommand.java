package de.yuripetukhov.search.plugins.ui.console;

record ParsedCommand(
        String name,
        String arguments
) {

    static ParsedCommand parse(String commandLine) {
        String normalized = commandLine.trim();

        if (normalized.isEmpty()) {
            return new ParsedCommand("", "");
        }

        int separatorIndex = normalized.indexOf(' ');

        if (separatorIndex < 0) {
            return new ParsedCommand(normalized, "");
        }

        return new ParsedCommand(
                normalized.substring(0, separatorIndex),
                normalized.substring(separatorIndex + 1).trim()
        );
    }
}
