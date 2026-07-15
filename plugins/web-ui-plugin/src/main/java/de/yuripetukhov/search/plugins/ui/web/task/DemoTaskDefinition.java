package de.yuripetukhov.search.plugins.ui.web.task;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public enum DemoTaskDefinition {
    UNIT_TESTS(
            "unit-tests",
            "Unit tests",
            "Run all Maven tests",
            List.of(maven("clean", "test")),
            null,
            List.of()
    ),
    FULL_VERIFY(
            "full-verify",
            "Full Maven verification",
            "Clean, test and package all modules",
            List.of(maven("clean", "verify")),
            null,
            List.of()
    ),
    BOOLEAN_JMH_QUICK(
            "boolean-jmh-quick",
            "Boolean search: Sorted vs Hash vs Lucene",
            "Quick JMH comparison of AND/OR count and result materialization",
            List.of(),
            ".*BooleanSearchJmhBenchmark.*",
            List.of(
                    "-p", "documentCount=2000",
                    "-p", "queryCount=100"
            )
    ),
    TOP_K_JMH_QUICK(
            "top-k-jmh-quick",
            "Top-k: full sort vs bounded heap",
            "Quick JMH comparison for top-10 and top-100 selection",
            List.of(),
            ".*TopKJmhBenchmark.*",
            List.of()
    ),
    PARALLEL_INDEXING_JMH_QUICK(
            "parallel-jmh-quick",
            "Parallel indexing",
            "Quick JMH comparison of cold and reused executors with 1/2/4/8 workers",
            List.of(),
            ".*ParallelIndexingJmhBenchmark.*",
            List.of("-p", "documentCount=1000,5000")
    ),
    LUCENE_TESTS(
            "lucene-tests",
            "Lucene adapter tests",
            "Build and test the Apache Lucene comparison module",
            List.of(maven(
                    "-pl",
                    "comparison-lucene",
                    "-am",
                    "clean",
                    "test"
            )),
            null,
            List.of()
    );

    private final String id;
    private final String title;
    private final String description;
    private final List<CommandStep> fixedSteps;
    private final String benchmarkPattern;
    private final List<String> benchmarkArguments;

    DemoTaskDefinition(
            String id,
            String title,
            String description,
            List<CommandStep> fixedSteps,
            String benchmarkPattern,
            List<String> benchmarkArguments
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.fixedSteps = List.copyOf(fixedSteps);
        this.benchmarkPattern = benchmarkPattern;
        this.benchmarkArguments = List.copyOf(benchmarkArguments);
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public boolean benchmark() {
        return benchmarkPattern != null;
    }

    List<CommandStep> steps() {
        if (!benchmark()) {
            return fixedSteps;
        }

        return benchmark(
                benchmarkPattern,
                benchmarkResultRelativePath().toString(),
                benchmarkArguments
        );
    }

    Path benchmarkResultFile(Path projectRoot) {
        if (!benchmark()) {
            throw new IllegalStateException(
                    "Task is not a benchmark: " + id
            );
        }
        return projectRoot.resolve(benchmarkResultRelativePath())
                .toAbsolutePath()
                .normalize();
    }

    public static DemoTaskDefinition byId(String id) {
        return Arrays.stream(values())
                .filter(task -> task.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown development task: " + id
                ));
    }

    private Path benchmarkResultRelativePath() {
        return Path.of(
                "runtime",
                "benchmark-results",
                id + ".json"
        );
    }

    private static List<CommandStep> benchmark(
            String pattern,
            String resultFile,
            List<String> benchmarkArguments
    ) {
        List<String> javaArguments = new ArrayList<>(List.of(
                "-jar",
                Path.of(
                        "search-benchmark",
                        "target",
                        "benchmarks.jar"
                ).toString(),
                pattern,
                "-wi",
                "1",
                "-i",
                "2",
                "-f",
                "1",
                "-w",
                "100ms",
                "-r",
                "150ms",
                "-rf",
                "json",
                "-rff",
                resultFile
        ));
        javaArguments.addAll(benchmarkArguments);

        return List.of(
                maven(
                        "-pl",
                        "search-benchmark",
                        "-am",
                        "package",
                        "-DskipTests"
                ),
                java(javaArguments.toArray(String[]::new))
        );
    }

    private static CommandStep maven(String... arguments) {
        List<String> command = new ArrayList<>();
        if (isWindows()) {
            command.add("cmd.exe");
            command.add("/d");
            command.add("/s");
            command.add("/c");
            command.add("mvn " + String.join(" ", arguments));
        } else {
            command.add("mvn");
            command.addAll(List.of(arguments));
        }
        return new CommandStep(command);
    }

    private static CommandStep java(String... arguments) {
        String executable = Path.of(
                System.getProperty("java.home"),
                "bin",
                isWindows() ? "java.exe" : "java"
        ).toString();

        List<String> command = new ArrayList<>();
        command.add(executable);
        command.addAll(List.of(arguments));
        return new CommandStep(command);
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT)
                .contains("win");
    }
}
