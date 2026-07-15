package de.yuripetukhov.search.plugins.ui.web.task;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoTaskManagerBenchmarkTest {

    @TempDir
    Path projectRoot;

    @Test
    void exposesPersistedJmhJsonAndBuildsQuickCommand() throws Exception {
        DemoTaskDefinition definition =
                DemoTaskDefinition.BOOLEAN_JMH_QUICK;
        Path resultFile = definition.benchmarkResultFile(projectRoot);
        Files.createDirectories(resultFile.getParent());
        Files.writeString(
                resultFile,
                "[{\"benchmark\":\"sample\",\"primaryMetric\":{\"score\":1.0}}]",
                StandardCharsets.UTF_8
        );

        try (DemoTaskManager manager = new DemoTaskManager(
                true,
                projectRoot
        )) {
            BenchmarkDemoSnapshot snapshot = manager
                    .benchmarkSnapshots()
                    .stream()
                    .filter(value -> value.taskId().equals(definition.id()))
                    .findFirst()
                    .orElseThrow();

            assertNotNull(snapshot.resultJson());
            assertTrue(snapshot.resultJson().startsWith("["));
            assertNotNull(snapshot.resultUpdatedAt());
            assertNull(snapshot.state());
        }

        var command = definition.steps().get(1).command();
        assertTrue(command.contains("-rf"));
        assertTrue(command.contains("json"));
        assertTrue(command.contains("-rff"));
        assertTrue(command.stream().anyMatch(value -> value.endsWith(
                "boolean-jmh-quick.json"
        )));
        assertTrue(command.contains("100ms"));
        assertTrue(command.contains("150ms"));
        assertTrue(command.contains("documentCount=2000"));
        assertTrue(command.contains("queryCount=100"));
    }

    @Test
    void ignoresMalformedOrMissingResultFiles() throws Exception {
        DemoTaskDefinition definition =
                DemoTaskDefinition.TOP_K_JMH_QUICK;
        Path resultFile = definition.benchmarkResultFile(projectRoot);
        Files.createDirectories(resultFile.getParent());
        Files.writeString(
                resultFile,
                "not-json",
                StandardCharsets.UTF_8
        );

        try (DemoTaskManager manager = new DemoTaskManager(
                true,
                projectRoot
        )) {
            BenchmarkDemoSnapshot malformed = manager
                    .benchmarkSnapshots()
                    .stream()
                    .filter(value -> value.taskId().equals(definition.id()))
                    .findFirst()
                    .orElseThrow();
            assertNull(malformed.resultJson());

            BenchmarkDemoSnapshot missing = manager
                    .benchmarkSnapshots()
                    .stream()
                    .filter(value -> value.taskId().equals(
                            DemoTaskDefinition.PARALLEL_INDEXING_JMH_QUICK.id()
                    ))
                    .findFirst()
                    .orElseThrow();
            assertNull(missing.resultJson());
        }
    }

    @Test
    void returnsNoBenchmarkDefinitionsWhenTasksAreDisabled() {
        try (DemoTaskManager manager = new DemoTaskManager(
                false,
                projectRoot
        )) {
            assertEquals(0, manager.benchmarkSnapshots().size());
            assertFalse(manager.enabled());
        }
    }
}
