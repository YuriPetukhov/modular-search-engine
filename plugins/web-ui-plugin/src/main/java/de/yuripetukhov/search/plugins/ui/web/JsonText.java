package de.yuripetukhov.search.plugins.ui.web;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

final class JsonText {

    private JsonText() {
    }

    static String quote(String value) {
        if (value == null) {
            return "null";
        }

        StringBuilder result = new StringBuilder(value.length() + 16);
        result.append('"');

        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (character < 0x20) {
                        result.append(String.format("\\u%04x", (int) character));
                    } else {
                        result.append(character);
                    }
                }
            }
        }

        return result.append('"').toString();
    }

    static String arrayOfStrings(Collection<String> values) {
        return array(values, JsonText::quote);
    }

    static <T> String array(
            Collection<T> values,
            Function<T, String> mapper
    ) {
        return values.stream()
                .map(mapper)
                .collect(Collectors.joining(",", "[", "]"));
    }

    static String stringMap(Map<String, String> values) {
        return values.entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> quote(entry.getKey())
                        + ":"
                        + quote(entry.getValue()))
                .collect(Collectors.joining(",", "{", "}"));
    }

    static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }
}
