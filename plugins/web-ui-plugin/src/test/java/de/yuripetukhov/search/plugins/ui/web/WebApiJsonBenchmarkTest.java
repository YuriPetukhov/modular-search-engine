package de.yuripetukhov.search.plugins.ui.web;

import de.yuripetukhov.search.plugins.ui.web.task.BenchmarkDemoSnapshot;
import de.yuripetukhov.search.plugins.ui.web.task.DemoTaskState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebApiJsonBenchmarkTest {

    @Test
    void embedsJmhResultAsJsonArrayInsteadOfQuotedText() {
        BenchmarkDemoSnapshot snapshot = new BenchmarkDemoSnapshot(
                "boolean-jmh-quick",
                "Boolean comparison",
                "Description",
                "run-1",
                DemoTaskState.SUCCEEDED,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:01Z"),
                Instant.parse("2026-01-01T10:00:02Z"),
                Instant.parse("2026-01-01T10:00:02Z"),
                "[{\"benchmark\":\"sample\",\"primaryMetric\":{\"score\":1.25}}]"
        );

        String json = WebApiJson.benchmarkSnapshots(List.of(snapshot));

        assertTrue(json.contains("\"results\":[{\"benchmark\":\"sample\""));
        assertTrue(json.contains("\"state\":\"SUCCEEDED\""));
        assertFalse(json.contains("\"benchmark\":true"));
    }
}
