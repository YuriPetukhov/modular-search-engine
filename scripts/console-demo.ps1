param(
    [string]$Config = "config/application-console.properties",
    [int]$DelaySeconds = 1
)

$ErrorActionPreference = "Stop"

$commands = @(
    "documents",

    "search and Java algorithms",
    "search or Java algorithms",

    "rank 10 Java",
    "rank 10 term frequency ranking",
    "rank 10 priority queues top k",

    "exact-compare 10 false search algorithms",
    "exact-compare 10 false full text search",

    "pattern-compare 20 false Java,search,indexing,ranking",

    "context-compare 20 false 4 search",

    "similar simhash-document-similarity 20 0.70",
    "similar jaccard-token-similarity 20 0.20",
    "similar-compare 20 0.20",

    "stats exact-corpus-statistics 20",
    "stats sketch-corpus-statistics 20",
    "stats-compare 20",

    "vector hashing-vector-search 10 Java search algorithms",
    "vector tfidf-vector-search 10 Java search algorithms",
    "vector-compare 10 Java search algorithms",
    "vector-compare 10 priority queue top k",

    "save",
    "exit"
)

Write-Host "Console demo profile: $Config"
Write-Host "Commands: $($commands.Count)"
Write-Host ""

$commandStream = {
    foreach ($command in $commands) {
        Write-Host ""
        Write-Host "> $command" -ForegroundColor Cyan
        $command

        if ($DelaySeconds -gt 0) {
            Start-Sleep -Seconds $DelaySeconds
        }
    }
}

& $commandStream | mvn -pl search-application exec:java "-Dexec.args=$Config"