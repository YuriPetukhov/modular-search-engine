package de.yuripetukhov.search.plugins.storage.binary;

import de.yuripetukhov.search.api.storage.SearchStateSnapshot;
import de.yuripetukhov.search.spi.storage.SearchStateStore;
import de.yuripetukhov.search.spi.storage.SearchStorageException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

final class BinarySearchStateStore
        implements SearchStateStore {

    private final Path snapshotPath;
    private final BinarySnapshotReader reader;
    private final BinarySnapshotWriter writer;
    private final AtomicSnapshotFileWriter fileWriter;

    BinarySearchStateStore(Path snapshotPath) {
        this(
                snapshotPath,
                BinaryStorageLimits.defaults()
        );
    }

    BinarySearchStateStore(
            Path snapshotPath,
            BinaryStorageLimits limits
    ) {
        this.snapshotPath = Objects.requireNonNull(
                snapshotPath,
                "Snapshot path must not be null"
        ).toAbsolutePath().normalize();

        BinaryStorageLimits normalizedLimits =
                Objects.requireNonNull(
                        limits,
                        "Binary storage limits must not be null"
                );

        this.reader = new BinarySnapshotReader(
                normalizedLimits
        );
        this.writer = new BinarySnapshotWriter(
                normalizedLimits
        );
        this.fileWriter = new AtomicSnapshotFileWriter();
    }

    @Override
    public SearchStateSnapshot load() {
        if (!Files.exists(snapshotPath)) {
            return SearchStateSnapshot.empty();
        }

        return reader.read(snapshotPath);
    }

    @Override
    public void save(SearchStateSnapshot snapshot) {
        Objects.requireNonNull(
                snapshot,
                "Search state snapshot must not be null"
        );

        try {
            fileWriter.write(
                    snapshotPath,
                    path -> writer.write(
                            path,
                            snapshot
                    )
            );
        } catch (IOException exception) {
            throw new SearchStorageException(
                    "Failed to save snapshot: " + snapshotPath,
                    exception
            );
        }
    }

    @Override
    public String location() {
        return snapshotPath.toString();
    }
}
