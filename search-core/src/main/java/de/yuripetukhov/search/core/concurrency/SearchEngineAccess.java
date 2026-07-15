package de.yuripetukhov.search.core.concurrency;

import java.util.Objects;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

public final class SearchEngineAccess {

    private final ReadWriteLock lock =
            new ReentrantReadWriteLock(true);

    public <T> T read(Supplier<? extends T> action) {
        Objects.requireNonNull(
                action,
                "Read action must not be null"
        );

        Lock readLock = lock.readLock();
        readLock.lock();

        try {
            return action.get();
        } finally {
            readLock.unlock();
        }
    }

    public void read(Runnable action) {
        Objects.requireNonNull(
                action,
                "Read action must not be null"
        );

        read(() -> {
            action.run();
            return null;
        });
    }

    public <T> T write(Supplier<? extends T> action) {
        Objects.requireNonNull(
                action,
                "Write action must not be null"
        );

        Lock writeLock = lock.writeLock();
        writeLock.lock();

        try {
            return action.get();
        } finally {
            writeLock.unlock();
        }
    }

    public void write(Runnable action) {
        Objects.requireNonNull(
                action,
                "Write action must not be null"
        );

        write(() -> {
            action.run();
            return null;
        });
    }
}
