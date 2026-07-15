package de.yuripetukhov.search.plugins.ui.web.task;

import java.time.Instant;
import java.util.UUID;

final class DemoTaskRun {

    private static final int MAX_LOG_CHARS = 300_000;

    private final String runId = UUID.randomUUID().toString();
    private final DemoTaskDefinition definition;
    private final Instant createdAt = Instant.now();
    private final StringBuilder log = new StringBuilder();

    private DemoTaskState state = DemoTaskState.QUEUED;
    private Instant startedAt;
    private Instant finishedAt;
    private Integer exitCode;
    private Process activeProcess;
    private boolean cancellationRequested;

    DemoTaskRun(DemoTaskDefinition definition) {
        this.definition = definition;
    }

    synchronized String runId() {
        return runId;
    }

    synchronized DemoTaskDefinition definition() {
        return definition;
    }

    synchronized void start() {
        if (cancellationRequested) {
            state = DemoTaskState.CANCELLED;
            finishedAt = Instant.now();
            return;
        }
        state = DemoTaskState.RUNNING;
        startedAt = Instant.now();
    }

    synchronized void activeProcess(Process process) {
        activeProcess = process;
        if (cancellationRequested) {
            process.destroyForcibly();
        }
    }

    synchronized void clearActiveProcess() {
        activeProcess = null;
    }

    synchronized boolean cancellationRequested() {
        return cancellationRequested;
    }

    synchronized void cancel() {
        cancellationRequested = true;
        if (state == DemoTaskState.QUEUED) {
            state = DemoTaskState.CANCELLED;
            finishedAt = Instant.now();
        }
        if (activeProcess != null) {
            activeProcess.destroyForcibly();
        }
    }

    synchronized void succeeded(int code) {
        state = cancellationRequested
                ? DemoTaskState.CANCELLED
                : DemoTaskState.SUCCEEDED;
        exitCode = code;
        finishedAt = Instant.now();
    }

    synchronized void failed(Integer code, Throwable failure) {
        if (cancellationRequested) {
            state = DemoTaskState.CANCELLED;
        } else {
            state = DemoTaskState.FAILED;
            if (failure != null) {
                append("ERROR: " + failure + System.lineSeparator());
            }
        }
        exitCode = code;
        finishedAt = Instant.now();
    }

    synchronized void append(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        log.append(text);
        if (log.length() > MAX_LOG_CHARS) {
            log.delete(0, log.length() - MAX_LOG_CHARS);
        }
    }

    synchronized DemoTaskSnapshot snapshot() {
        return new DemoTaskSnapshot(
                runId,
                definition.id(),
                definition.title(),
                state,
                createdAt,
                startedAt,
                finishedAt,
                exitCode,
                log.toString()
        );
    }
}
