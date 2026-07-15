package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.runtime.RuntimeSettings;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

record WebConfiguration(
        String host,
        int port,
        boolean openBrowser,
        Path projectRoot,
        long uploadMaxBytes,
        boolean developmentTasksEnabled
) {

    static WebConfiguration from(RuntimeSettings settings) {
        Objects.requireNonNull(settings, "Runtime settings must not be null");

        String host = settings.optional("web.host", "127.0.0.1");
        int port = parsePort(
                settings.optional("web.port", "8080"),
                "web.port"
        );
        long uploadMaxBytes = parsePositiveLong(
                settings.optional(
                        "web.upload.max-bytes",
                        "5242880"
                ),
                "web.upload.max-bytes"
        );
        boolean tasksEnabled = settings.booleanValue(
                "web.development-tasks.enabled",
                false
        );

        if (tasksEnabled && !isLoopbackHost(host)) {
            throw new IllegalStateException(
                    "Development tasks may only be enabled on a loopback host"
            );
        }

        return new WebConfiguration(
                host,
                port,
                settings.booleanValue("web.open-browser", true),
                Path.of(settings.optional("web.project-root", "."))
                        .toAbsolutePath()
                        .normalize(),
                uploadMaxBytes,
                tasksEnabled
        );
    }

    String baseUrl() {
        return baseUrl(port);
    }

    String baseUrl(int actualPort) {
        if (actualPort <= 0 || actualPort > 65535) {
            throw new IllegalArgumentException(
                    "Actual web port must be from 1 to 65535"
            );
        }

        String displayHost = switch (host.toLowerCase(Locale.ROOT)) {
            case "0.0.0.0", "::" -> "localhost";
            default -> host;
        };

        return "http://" + displayHost + ":" + actualPort;
    }

    private static boolean isLoopbackHost(String host) {
        String value = host.trim().toLowerCase(Locale.ROOT);
        return value.equals("127.0.0.1")
                || value.equals("localhost")
                || value.equals("::1")
                || value.equals("[::1]");
    }

    private static int parsePort(String value, String key) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0 || parsed > 65535) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    key + " must be an integer from 0 to 65535",
                    exception
            );
        }
    }

    private static long parsePositiveLong(String value, String key) {
        try {
            long parsed = Long.parseLong(value);
            if (parsed <= 0) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    key + " must be a positive integer",
                    exception
            );
        }
    }
}
