package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.spi.storage.SearchStorageException;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

final class BinarySnapshotFormat {

    private static final byte[] MAGIC = {
            'M', 'S', 'E', 'I', 'D', 'X', '0', '1'
    };

    static final int CURRENT_VERSION = 2;
    static final int OLDEST_SUPPORTED_VERSION = 1;

    private BinarySnapshotFormat() {
    }

    static byte[] magic() {
        return MAGIC.clone();
    }

    static void writeHeader(DataOutputStream output)
            throws IOException {

        output.write(MAGIC);
        output.writeInt(CURRENT_VERSION);
    }

    static int readVersion(
            DataInputStream input,
            Path snapshotPath
    ) throws IOException {

        byte[] actual = input.readNBytes(MAGIC.length);

        if (actual.length != MAGIC.length) {
            throw new EOFException(
                    "Missing snapshot header"
            );
        }

        if (!Arrays.equals(actual, MAGIC)) {
            throw new SearchStorageException(
                    "Invalid snapshot header: "
                            + snapshotPath
            );
        }

        int version = input.readInt();

        if (version < OLDEST_SUPPORTED_VERSION
                || version > CURRENT_VERSION) {
            throw new SearchStorageException(
                    "Unsupported snapshot version "
                            + version
                            + " in "
                            + snapshotPath
            );
        }

        return version;
    }
}
