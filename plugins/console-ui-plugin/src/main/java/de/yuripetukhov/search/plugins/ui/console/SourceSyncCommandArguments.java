package de.yuripetukhov.search.plugins.ui.console;

record SourceSyncCommandArguments(
        String sourceId,
        int parallelism
) {

    static SourceSyncCommandArguments parse(String arguments) {
        if (arguments == null || arguments.isBlank()) {
            throw usage();
        }

        String trimmed = arguments.trim();
        int separator = trimmed.lastIndexOf(' ');

        if (separator <= 0) {
            throw usage();
        }

        String sourceId = trimmed.substring(0, separator).trim();
        String parallelismValue = trimmed
                .substring(separator + 1)
                .trim();

        int parallelism;

        try {
            parallelism = Integer.parseInt(parallelismValue);
        } catch (NumberFormatException exception) {
            throw usage();
        }

        if (sourceId.isBlank() || parallelism <= 0) {
            throw usage();
        }

        return new SourceSyncCommandArguments(
                sourceId,
                parallelism
        );
    }

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: source-sync <source-id> <positive-threads>"
        );
    }
}
