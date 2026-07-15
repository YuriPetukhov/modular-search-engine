package de.yuripetukhov.search.plugins.ui.web.task;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class DemoTaskManager implements AutoCloseable {

    private final boolean enabled;
    private final Path projectRoot;
    private final Map<String, DemoTaskRun> runs =
            new ConcurrentHashMap<>();
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(
                        runnable,
                        "web-development-task"
                );
                thread.setDaemon(true);
                return thread;
            });

    public DemoTaskManager(boolean enabled, Path projectRoot) {
        this.enabled = enabled;
        this.projectRoot = Objects.requireNonNull(
                projectRoot,
                "Project root must not be null"
        ).toAbsolutePath().normalize();
    }

    public boolean enabled() {
        return enabled;
    }

    public List<DemoTaskDefinition> definitions() {
        return enabled
                ? List.of(DemoTaskDefinition.values())
                : List.of();
    }

    public DemoTaskSnapshot submit(String taskId) {
        ensureEnabled();
        DemoTaskDefinition definition =
                DemoTaskDefinition.byId(taskId);
        prepareBenchmarkOutput(definition);

        DemoTaskRun run = new DemoTaskRun(definition);
        runs.put(run.runId(), run);
        executor.submit(() -> execute(run));
        return run.snapshot();
    }

    public List<DemoTaskSnapshot> snapshots() {
        return runs.values()
                .stream()
                .map(DemoTaskRun::snapshot)
                .sorted(Comparator.comparing(
                        DemoTaskSnapshot::createdAt
                ).reversed())
                .limit(30)
                .toList();
    }

    public List<BenchmarkDemoSnapshot> benchmarkSnapshots() {
        if (!enabled) {
            return List.of();
        }

        return Arrays.stream(DemoTaskDefinition.values())
                .filter(DemoTaskDefinition::benchmark)
                .map(this::benchmarkSnapshot)
                .toList();
    }

    public DemoTaskSnapshot snapshot(String runId) {
        DemoTaskRun run = runs.get(runId);
        if (run == null) {
            throw new IllegalArgumentException(
                    "Unknown task run: " + runId
            );
        }
        return run.snapshot();
    }

    public DemoTaskSnapshot cancel(String runId) {
        DemoTaskRun run = runs.get(runId);
        if (run == null) {
            throw new IllegalArgumentException(
                    "Unknown task run: " + runId
            );
        }
        run.cancel();
        return run.snapshot();
    }

    private BenchmarkDemoSnapshot benchmarkSnapshot(
            DemoTaskDefinition definition
    ) {
        DemoTaskSnapshot latestRun = runs.values()
                .stream()
                .filter(run -> run.definition() == definition)
                .map(DemoTaskRun::snapshot)
                .max(Comparator.comparing(DemoTaskSnapshot::createdAt))
                .orElse(null);

        Path resultFile = definition.benchmarkResultFile(projectRoot);
        String resultJson = readBenchmarkResult(resultFile);
        Instant updatedAt = lastModified(resultFile);

        return new BenchmarkDemoSnapshot(
                definition.id(),
                definition.title(),
                definition.description(),
                latestRun == null ? null : latestRun.runId(),
                latestRun == null ? null : latestRun.state(),
                latestRun == null ? null : latestRun.createdAt(),
                latestRun == null ? null : latestRun.startedAt(),
                latestRun == null ? null : latestRun.finishedAt(),
                updatedAt,
                resultJson
        );
    }

    private void prepareBenchmarkOutput(DemoTaskDefinition definition) {
        if (!definition.benchmark()) {
            return;
        }

        try {
            Files.createDirectories(
                    definition.benchmarkResultFile(projectRoot)
                            .getParent()
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Failed to prepare benchmark result directory",
                    exception
            );
        }
    }

    private String readBenchmarkResult(Path resultFile) {
        if (!Files.isRegularFile(resultFile)) {
            return null;
        }

        try {
            String json = Files.readString(
                    resultFile,
                    StandardCharsets.UTF_8
            ).trim();

            if (!json.startsWith("[") || !json.endsWith("]")) {
                return null;
            }

            return json;
        } catch (IOException exception) {
            return null;
        }
    }

    private Instant lastModified(Path resultFile) {
        if (!Files.isRegularFile(resultFile)) {
            return null;
        }

        try {
            return Files.getLastModifiedTime(resultFile).toInstant();
        } catch (IOException exception) {
            return null;
        }
    }

    private void execute(DemoTaskRun run) {
        run.start();
        if (run.cancellationRequested()) {
            return;
        }

        Integer lastExitCode = null;

        try {
            for (CommandStep step : run.definition().steps()) {
                if (run.cancellationRequested()) {
                    run.failed(lastExitCode, null);
                    return;
                }

                run.append(
                        "$ "
                                + String.join(" ", step.command())
                                + System.lineSeparator()
                );

                Process process = new ProcessBuilder(step.command())
                        .directory(projectRoot.toFile())
                        .redirectErrorStream(true)
                        .start();

                run.activeProcess(process);

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                process.getInputStream(),
                                StandardCharsets.UTF_8
                        )
                )) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        run.append(line + System.lineSeparator());
                    }
                }

                lastExitCode = process.waitFor();
                run.clearActiveProcess();

                if (lastExitCode != 0) {
                    run.failed(lastExitCode, null);
                    return;
                }
            }

            run.succeeded(lastExitCode == null ? 0 : lastExitCode);
        } catch (IOException exception) {
            run.failed(lastExitCode, exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            run.failed(lastExitCode, exception);
        } finally {
            run.clearActiveProcess();
        }
    }

    private void ensureEnabled() {
        if (!enabled) {
            throw new IllegalStateException(
                    "Development tasks are disabled"
            );
        }
    }

    @Override
    public void close() {
        for (DemoTaskRun run : new ArrayList<>(runs.values())) {
            run.cancel();
        }
        executor.shutdownNow();
    }
}
