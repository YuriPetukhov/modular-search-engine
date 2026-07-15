package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.api.search.Document;

import java.util.ArrayList;
import java.util.List;

final class TsvUploadParser {

    List<Document> parse(String content) {
        if (content == null) {
            throw new IllegalArgumentException(
                    "Uploaded TSV content must not be null"
            );
        }

        List<Document> documents = new ArrayList<>();
        String[] lines = content.split("\\R", -1);

        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            String trimmed = line.trim();

            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }

            int separator = line.indexOf('\t');
            if (separator <= 0 || separator == line.length() - 1) {
                throw new IllegalArgumentException(
                        "Invalid TSV at line "
                                + (index + 1)
                                + ": expected document-id<TAB>text"
                );
            }

            documents.add(new Document(
                    line.substring(0, separator),
                    line.substring(separator + 1)
            ));
        }

        if (documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded TSV does not contain documents"
            );
        }

        return List.copyOf(documents);
    }
}
