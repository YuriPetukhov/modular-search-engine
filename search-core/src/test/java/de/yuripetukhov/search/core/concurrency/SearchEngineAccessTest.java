package de.yuripetukhov.search.core.concurrency;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchEngineAccessTest {

    @Test
    @Timeout(5)
    void allowsTwoReadActionsToRunAtTheSameTime() throws Exception {
        SearchEngineAccess access = new SearchEngineAccess();
        CountDownLatch readersEntered = new CountDownLatch(2);
        CountDownLatch releaseReaders = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Future<Integer> first = executor.submit(() ->
                    access.read(() -> {
                        readersEntered.countDown();
                        await(releaseReaders);
                        return 1;
                    })
            );
            Future<Integer> second = executor.submit(() ->
                    access.read(() -> {
                        readersEntered.countDown();
                        await(releaseReaders);
                        return 2;
                    })
            );

            assertTrue(
                    readersEntered.await(2, TimeUnit.SECONDS),
                    "Both readers should enter before either is released"
            );

            releaseReaders.countDown();

            assertEquals(1, first.get().intValue());
            assertEquals(2, second.get().intValue());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @Timeout(5)
    void writeActionWaitsUntilActiveReadActionFinishes()
            throws Exception {

        SearchEngineAccess access = new SearchEngineAccess();
        CountDownLatch readerEntered = new CountDownLatch(1);
        CountDownLatch releaseReader = new CountDownLatch(1);
        CountDownLatch writerEntered = new CountDownLatch(1);
        CountDownLatch writerReady = new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {

            Future<?> reader = executor.submit(() ->
                    access.read(() -> {
                        readerEntered.countDown();
                        await(releaseReader);
                    })
            );

            assertTrue(readerEntered.await(2, TimeUnit.SECONDS));

            Future<?> writer = executor.submit(() -> {
                writerReady.countDown();
                access.write(writerEntered::countDown);
            });

            assertTrue(writerReady.await(2, TimeUnit.SECONDS));
            assertFalse(
                    writerEntered.await(150, TimeUnit.MILLISECONDS),
                    "Writer must not enter while a reader holds the lock"
            );

            releaseReader.countDown();

            assertTrue(writerEntered.await(2, TimeUnit.SECONDS));
            reader.get();
            writer.get();
        } finally {
            executor.shutdownNow();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(2, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Timed out while waiting in test action"
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
