package de.yuripetukhov.search.plugins.ui.web;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class LimitedInputReader {

    private LimitedInputReader() {
    }

    static String readUtf8(InputStream input, long maxBytes)
            throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0L;
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        int read;
        while ((read = input.read(buffer)) >= 0) {
            total += read;
            if (total > maxBytes) {
                throw new IllegalArgumentException(
                        "Uploaded file exceeds the configured limit of "
                                + maxBytes
                                + " bytes"
                );
            }
            output.write(buffer, 0, read);
        }

        return output.toString(StandardCharsets.UTF_8);
    }
}
