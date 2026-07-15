package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.spi.storage.SearchStorageException;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

final class BinarySnapshotValueCodec {

    private final BinaryStorageLimits limits;

    BinarySnapshotValueCodec(BinaryStorageLimits limits) {
        this.limits = limits;
    }

    int readDocumentCount(
            DataInputStream input,
            Path snapshotPath
    ) throws IOException {

        return readBoundedCount(
                input,
                limits.maxDocuments(),
                "document count",
                snapshotPath
        );
    }

    int readTermCount(
            DataInputStream input,
            Path snapshotPath
    ) throws IOException {

        return readBoundedCount(
                input,
                limits.maxTermsPerDocument(),
                "term count",
                snapshotPath
        );
    }

    String readString(
            DataInputStream input,
            Path snapshotPath
    ) throws IOException {

        int byteCount = readBoundedCount(
                input,
                limits.maxStringBytes(),
                "string byte count",
                snapshotPath
        );

        byte[] bytes = input.readNBytes(byteCount);

        if (bytes.length != byteCount) {
            throw new EOFException(
                    "String data is truncated"
            );
        }

        return new String(
                bytes,
                StandardCharsets.UTF_8
        );
    }

    void writeDocumentCount(
            DataOutputStream output,
            int value
    ) throws IOException {

        writeBoundedCount(
                output,
                value,
                limits.maxDocuments(),
                "document count"
        );
    }

    void writeTermCount(
            DataOutputStream output,
            int value
    ) throws IOException {

        writeBoundedCount(
                output,
                value,
                limits.maxTermsPerDocument(),
                "term count"
        );
    }

    void writeString(
            DataOutputStream output,
            String value
    ) throws IOException {

        byte[] bytes = value.getBytes(
                StandardCharsets.UTF_8
        );

        if (bytes.length > limits.maxStringBytes()) {
            throw new SearchStorageException(
                    "String is too large for snapshot: "
                            + bytes.length
                            + " bytes"
            );
        }

        output.writeInt(bytes.length);
        output.write(bytes);
    }

    private int readBoundedCount(
            DataInputStream input,
            int maximum,
            String fieldName,
            Path snapshotPath
    ) throws IOException {

        int value = input.readInt();

        if (value < 0 || value > maximum) {
            throw new SearchStorageException(
                    "Invalid "
                            + fieldName
                            + " "
                            + value
                            + " in "
                            + snapshotPath
            );
        }

        return value;
    }

    private void writeBoundedCount(
            DataOutputStream output,
            int value,
            int maximum,
            String fieldName
    ) throws IOException {

        if (value < 0 || value > maximum) {
            throw new SearchStorageException(
                    "Invalid "
                            + fieldName
                            + " "
                            + value
                            + " for snapshot"
            );
        }

        output.writeInt(value);
    }
}
