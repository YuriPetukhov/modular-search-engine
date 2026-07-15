param(
    [switch]$SkipTests
)

$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$runtimePluginDirectory = Join-Path $projectRoot "runtime\plugins"

$pluginProjects = @(
    "basic-search-service-plugin",
    "basic-text-analysis-plugin",
    "basic-tokenizer-plugin",
    "binary-search-state-store-plugin",
    "bm25-ranking-plugin",
    "bounded-priority-queue-top-k-plugin",
    "console-ui-plugin",
    "exact-text-search-plugin",
    "multi-pattern-search-plugin",
    "context-search-plugin",
    "similarity-search-plugin",
    "corpus-statistics-plugin",
    "vector-search-plugin",
    "full-sort-top-k-plugin",
    "hash-inverted-index-plugin",
    "parallel-segment-indexing-plugin",
    "sorted-inverted-index-plugin",
    "term-statistics-index-plugin",
    "tsv-document-source-plugin",
    "sitemap-document-source-plugin",
    "web-ui-plugin"
)

Push-Location $projectRoot
try {
    if ($SkipTests) {
        & mvn clean package -DskipTests
    }
    else {
        & mvn clean verify
    }

    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed with exit code $LASTEXITCODE."
    }

    New-Item `
        -ItemType Directory `
        -Force `
        -Path $runtimePluginDirectory | Out-Null

    Get-ChildItem `
        -Path $runtimePluginDirectory `
        -Filter "*.jar" `
        -File `
        -ErrorAction SilentlyContinue |
        Remove-Item -Force

    foreach ($pluginProject in $pluginProjects) {
        $targetDirectory = Join-Path `
            $projectRoot `
            "plugins\$pluginProject\target"

        $jarCandidates = @(
            Get-ChildItem `
                -Path $targetDirectory `
                -Filter "$pluginProject-*.jar" `
                -File |
            Where-Object {
                $_.Name -notlike "original-*" -and
                $_.Name -notlike "*-sources.jar" -and
                $_.Name -notlike "*-javadoc.jar" -and
                $_.Name -notlike "*-tests.jar"
            }
        )

        if ($jarCandidates.Count -ne 1) {
            throw "Expected exactly one runtime JAR for $pluginProject, found $($jarCandidates.Count)."
        }

        Copy-Item `
            -Path $jarCandidates[0].FullName `
            -Destination $runtimePluginDirectory `
            -Force
    }

    $copiedCount = @(
        Get-ChildItem `
            -Path $runtimePluginDirectory `
            -Filter "*.jar" `
            -File
    ).Count

    if ($copiedCount -ne $pluginProjects.Count) {
        throw "Expected $($pluginProjects.Count) plugin JARs, found $copiedCount."
    }

    Write-Host "Runtime prepared successfully."
    Write-Host "Plugin directory: $runtimePluginDirectory"
    Write-Host "Plugin JAR count: $copiedCount"
}
finally {
    Pop-Location
}
