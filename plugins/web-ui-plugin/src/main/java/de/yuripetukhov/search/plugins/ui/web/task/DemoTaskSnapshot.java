package de.yuripetukhov.search.plugins.ui.web.task;

import java.time.Instant;

public record DemoTaskSnapshot(
        String runId,
        String taskId,
        String title,
        DemoTaskState state,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        Integer exitCode,
        String log
) {
}
