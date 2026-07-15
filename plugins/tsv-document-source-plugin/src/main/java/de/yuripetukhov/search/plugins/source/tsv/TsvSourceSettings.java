package de.yuripetukhov.search.plugins.source.tsv;

import de.yuripetukhov.search.api.source.SourceDescriptor;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;

record TsvSourceSettings(
        Path path,
        Charset charset,
        char delimiter,
        String commentPrefix
) {

    static TsvSourceSettings from(
            SourceDescriptor descriptor
    ) {
        Path path = Path.of(
                descriptor.requiredProperty("path")
        ).toAbsolutePath().normalize();

        Charset charset;
        String charsetName = descriptor.optionalProperty(
                "charset",
                StandardCharsets.UTF_8.name()
        );

        try {
            charset = Charset.forName(charsetName);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(
                    "Unsupported TSV charset: " + charsetName,
                    exception
            );
        }

        char delimiter = delimiter(
                descriptor.optionalProperty(
                        "delimiter",
                        "tab"
                )
        );

        String commentPrefix = descriptor.optionalProperty(
                "comment-prefix",
                "#"
        );

        return new TsvSourceSettings(
                path,
                charset,
                delimiter,
                commentPrefix
        );
    }

    private static char delimiter(String value) {
        String normalized = value.trim()
                .toLowerCase(Locale.ROOT);

        return switch (normalized) {
            case "tab", "\\t" -> '\t';
            case "comma" -> ',';
            case "semicolon" -> ';';
            case "pipe" -> '|';
            default -> {
                if (value.length() != 1) {
                    throw new IllegalArgumentException(
                            "TSV delimiter must be tab, comma, "
                                    + "semicolon, pipe or one character: "
                                    + value
                    );
                }
                yield value.charAt(0);
            }
        };
    }
}
