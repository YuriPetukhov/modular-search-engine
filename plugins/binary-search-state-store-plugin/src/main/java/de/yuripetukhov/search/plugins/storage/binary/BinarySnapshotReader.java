package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;
import de.yuripetukhov.search.spi.storage.SearchStorageException;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class BinarySnapshotReader {

    private final BinarySnapshotValueCodec codec;

    BinarySnapshotReader(BinaryStorageLimits limits) {
        this.codec = new BinarySnapshotValueCodec(limits);
    }

    SearchStateSnapshot read(Path snapshotPath) {
        try (DataInputStream input = new DataInputStream(
                new BufferedInputStream(
                        Files.newInputStream(snapshotPath)
                )
        )) {
            return readSnapshot(
                    input,
                    snapshotPath
            );
        } catch (SearchStorageException exception) {
            throw exception;
        } catch (EOFException exception) {
            throw new SearchStorageException(
                    "Snapshot is truncated: " + snapshotPath,
                    exception
            );
        } catch (IOException | IllegalArgumentException exception) {
            throw new SearchStorageException(
                    "Failed to load snapshot: " + snapshotPath,
                    exception
            );
        }
    }

    private SearchStateSnapshot readSnapshot(
            DataInputStream input,
            Path snapshotPath
    ) throws IOException {

        int version = BinarySnapshotFormat.readVersion(
                input,
                snapshotPath
        );

        int documentCount = codec.readDocumentCount(
                input,
                snapshotPath
        );

        List<StoredDocumentSnapshot> documents =
                new ArrayList<>(documentCount);

        for (int index = 0;
                index < documentCount;
                index++) {

            documents.add(
                    readDocument(
                            input,
                            version,
                            snapshotPath
                    )
            );
        }

        if (input.read() != -1) {
            throw new SearchStorageException(
                    "Snapshot contains trailing data: "
                            + snapshotPath
            );
        }

        return new SearchStateSnapshot(documents);
    }

    private StoredDocumentSnapshot readDocument(
            DataInputStream input,
            int version,
            Path snapshotPath
    ) throws IOException {

        String documentId = codec.readString(
                input,
                snapshotPath
        );
        String text = codec.readString(
                input,
                snapshotPath
        );
        String title = version >= 2
                ? codec.readString(input, snapshotPath)
                : "";
        String uri = version >= 2
                ? codec.readString(input, snapshotPath)
                : "";

        int termCount = codec.readTermCount(
                input,
                snapshotPath
        );

        List<String> terms = new ArrayList<>(termCount);

        for (int termIndex = 0;
                termIndex < termCount;
                termIndex++) {

            terms.add(
                    codec.readString(
                            input,
                            snapshotPath
                    )
            );
        }

        return new StoredDocumentSnapshot(
                documentId,
                text,
                title,
                uri,
                terms
        );
    }
}
