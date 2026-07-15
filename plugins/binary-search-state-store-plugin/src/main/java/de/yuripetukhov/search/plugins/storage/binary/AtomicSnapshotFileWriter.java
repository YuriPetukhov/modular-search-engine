package de.yuripetukhov.search.plugins.storage.binary;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class AtomicSnapshotFileWriter {

    void write(
            Path target,
            SnapshotWriteAction action
    ) throws IOException {

        Path parent = target.getParent();
        Path temporaryPath = temporaryPath(target);

        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }

            action.write(temporaryPath);
            replaceAtomically(
                    temporaryPath,
                    target
            );
        } finally {
            deleteTemporaryFile(temporaryPath);
        }
    }

    private Path temporaryPath(Path target) {
        String fileName = target.getFileName().toString();

        return target.resolveSibling(
                fileName + ".tmp"
        );
    }

    private void deleteTemporaryFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {

        }
    }

    private void replaceAtomically(
            Path source,
            Path target
    ) throws IOException {

        try {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    @FunctionalInterface
    interface SnapshotWriteAction {

        void write(Path path) throws IOException;
    }
}
