package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;
import de.yuripetukhov.search.spi.storage.SearchStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BinarySearchStateStoreTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void returnsEmptySnapshotWhenFileDoesNotExist() {
        BinarySearchStateStore store =
                new BinarySearchStateStore(
                        temporaryDirectory.resolve(
                                "missing.bin"
                        )
                );

        assertEquals(
                SearchStateSnapshot.empty(),
                store.load()
        );
    }

    @Test
    void savesAndLoadsUnicodeSnapshotWithMetadata() {
        BinarySearchStateStore store =
                new BinarySearchStateStore(
                        temporaryDirectory.resolve(
                                "index.bin"
                        )
                );

        SearchStateSnapshot expected =
                new SearchStateSnapshot(
                        List.of(
                                new StoredDocumentSnapshot(
                                        "d1",
                                        "Привет, Java",
                                        "Руководство по Java",
                                        "https://docs.example.org/java",
                                        List.of(
                                                "привет",
                                                "java"
                                        )
                                ),
                                new StoredDocumentSnapshot(
                                        "d2",
                                        "Algorithms",
                                        List.of("algorithms")
                                )
                        )
                );

        store.save(expected);

        assertEquals(expected, store.load());
    }

    @Test
    void loadsVersionOneSnapshotWithoutMetadata() throws IOException {
        Path path = temporaryDirectory.resolve("version-one.bin");

        try (DataOutputStream output = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(path))
        )) {
            output.write(BinarySnapshotFormat.magic());
            output.writeInt(1);
            output.writeInt(1);
            writeString(output, "d1");
            writeString(output, "Legacy document");
            output.writeInt(2);
            writeString(output, "legacy");
            writeString(output, "document");
        }

        SearchStateSnapshot snapshot =
                new BinarySearchStateStore(path).load();

        assertEquals(
                new SearchStateSnapshot(List.of(
                        new StoredDocumentSnapshot(
                                "d1",
                                "Legacy document",
                                List.of("legacy", "document")
                        )
                )),
                snapshot
        );
    }

    @Test
    void rejectsCorruptedHeader() throws IOException {
        Path path = temporaryDirectory.resolve(
                "corrupted.bin"
        );

        Files.write(path, new byte[]{1, 2, 3, 4});

        BinarySearchStateStore store =
                new BinarySearchStateStore(path);

        assertThrows(
                SearchStorageException.class,
                store::load
        );
    }

    @Test
    void rejectsSnapshotAboveConfiguredDocumentLimit()
            throws IOException {

        Path path = temporaryDirectory.resolve(
                "too-many-documents.bin"
        );

        try (DataOutputStream output = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(path))
        )) {
            BinarySnapshotFormat.writeHeader(output);
            output.writeInt(2);
        }

        BinarySearchStateStore store =
                new BinarySearchStateStore(
                        path,
                        new BinaryStorageLimits(
                                1,
                                10,
                                1_000
                        )
                );

        assertThrows(
                SearchStorageException.class,
                store::load
        );
    }

    @Test
    void rejectsStringAboveConfiguredStringLimit() {
        Path path = temporaryDirectory.resolve(
                "too-large-string.bin"
        );

        BinarySearchStateStore store =
                new BinarySearchStateStore(
                        path,
                        new BinaryStorageLimits(
                                10,
                                10,
                                5
                        )
                );

        SearchStateSnapshot snapshot =
                new SearchStateSnapshot(List.of(
                        new StoredDocumentSnapshot(
                                "d1",
                                "Text longer than limit",
                                List.of("text")
                        )
                ));

        assertThrows(
                SearchStorageException.class,
                () -> store.save(snapshot)
        );
    }

    private static void writeString(
            DataOutputStream output,
            String value
    ) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        output.writeInt(bytes.length);
        output.write(bytes);
    }
}
