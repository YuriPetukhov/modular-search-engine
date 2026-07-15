package de.yuripetukhov.search.plugins.ui.web.task;

import java.time.Instant;

public record BenchmarkDemoSnapshot(
        String taskId,
        String title,
        String description,
        String runId,
        DemoTaskState state,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        Instant resultUpdatedAt,
        String resultJson
) {
}
