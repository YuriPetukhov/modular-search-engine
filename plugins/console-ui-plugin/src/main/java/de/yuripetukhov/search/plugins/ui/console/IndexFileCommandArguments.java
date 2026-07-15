package de.yuripetukhov.search.plugins.ui.console;

import java.nio.file.Path;

record IndexFileCommandArguments(
        int parallelism,
        Path path
) {

    static IndexFileCommandArguments parse(String arguments) {
        if (arguments == null || arguments.isBlank()) {
            throw usage();
        }

        String trimmed = arguments.trim();
        int separator = trimmed.indexOf(' ');

        if (separator < 0) {
            throw usage();
        }

        String parallelismValue =
                trimmed.substring(0, separator).trim();

        String pathValue =
                trimmed.substring(separator + 1).trim();

        if (pathValue.length() >= 2
                && pathValue.startsWith("\"")
                && pathValue.endsWith("\"")) {
            pathValue = pathValue.substring(
                    1,
                    pathValue.length() - 1
            );
        }

        int parallelism;

        try {
            parallelism = Integer.parseInt(parallelismValue);
        } catch (NumberFormatException exception) {
            throw usage();
        }

        if (parallelism <= 0 || pathValue.isBlank()) {
            throw usage();
        }

        return new IndexFileCommandArguments(
                parallelism,
                Path.of(pathValue)
        );
    }

    private static IllegalArgumentException usage() {
        return new IllegalArgumentException(
                "Usage: index-file <positive-threads> <tsv-path>"
        );
    }
}
