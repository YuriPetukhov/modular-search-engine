package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.api.storage.StoredDocumentSnapshot;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;

final class BinarySnapshotWriter {

    private final BinarySnapshotValueCodec codec;

    BinarySnapshotWriter(BinaryStorageLimits limits) {
        this.codec = new BinarySnapshotValueCodec(limits);
    }

    void write(
            Path path,
            SearchStateSnapshot snapshot
    ) throws IOException {

        try (FileOutputStream fileOutput =
                     new FileOutputStream(path.toFile());
             DataOutputStream output = new DataOutputStream(
                     new BufferedOutputStream(fileOutput)
             )) {

            BinarySnapshotFormat.writeHeader(output);
            codec.writeDocumentCount(
                    output,
                    snapshot.documentCount()
            );

            for (StoredDocumentSnapshot document :
                    snapshot.documents()) {

                writeDocument(
                        output,
                        document
                );
            }

            output.flush();
            fileOutput.getFD().sync();
        }
    }

    private void writeDocument(
            DataOutputStream output,
            StoredDocumentSnapshot document
    ) throws IOException {

        codec.writeString(
                output,
                document.documentId()
        );
        codec.writeString(
                output,
                document.text()
        );
        codec.writeString(
                output,
                document.title()
        );
        codec.writeString(
                output,
                document.uri()
        );
        codec.writeTermCount(
                output,
                document.terms().size()
        );

        for (String term : document.terms()) {
            codec.writeString(output, term);
        }
    }
}
