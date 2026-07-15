param(
    [string]$BaseUrl = "http://127.0.0.1:8080",
    [int]$Limit = 10,
    [int]$ContextWords = 6,
    [double]$MinSimilarityScore = 0.80,
    [int]$TopTerms = 20
)

$ErrorActionPreference = "Stop"


function Invoke-DemoGet {
    param(
        [string]$Name,
        [string]$Path
    )

    Write-Host ""
    Write-Host "=== $Name ===" -ForegroundColor Cyan
    Invoke-RestMethod `
        -Method Get `
        -Uri "$BaseUrl$Path"
}

function Invoke-DemoPost {
    param(
        [string]$Name,
        [string]$Path,
        [hashtable]$Body
    )

    Write-Host ""
    Write-Host "=== $Name ===" -ForegroundColor Cyan
    Invoke-RestMethod `
        -Method Post `
        -Uri "$BaseUrl$Path" `
        -ContentType "application/x-www-form-urlencoded" `
        -Body $Body
}

Write-Host "Search modes API demo against $BaseUrl" -ForegroundColor Green
Write-Host "Make sure the Web profile is running and the corpus is already indexed/synced."

Invoke-DemoGet `
    -Name "Server status" `
    -Path "/api/status"


Invoke-DemoPost `
    -Name "Boolean AND search" `
    -Path "/api/search/boolean" `
    -Body @{
        query = "configuration file"
        mode = "AND"
    }

Invoke-DemoPost `
    -Name "Boolean OR search" `
    -Path "/api/search/boolean" `
    -Body @{
        query = "configuration plugin"
        mode = "OR"
    }

Invoke-DemoPost `
    -Name "Ranked BM25 search" `
    -Path "/api/search/ranked" `
    -Body @{
        query = "configuration"
        limit = "$Limit"
    }

Invoke-DemoPost `
    -Name "Exact phrase search: Boyer-Moore" `
    -Path "/api/search/exact" `
    -Body @{
        query = "configuration file"
        algorithmId = "boyer-moore-exact-search"
        limit = "$Limit"
        caseSensitive = "false"
    }

Invoke-DemoPost `
    -Name "Exact phrase compare" `
    -Path "/api/search/exact/compare" `
    -Body @{
        query = "configuration file"
        limit = "$Limit"
        caseSensitive = "false"
    }

Invoke-DemoPost `
    -Name "Multi-pattern search: Aho-Corasick" `
    -Path "/api/search/patterns" `
    -Body @{
        patterns = "configuration`ntheme`nplugin`nnavigation"
        algorithmId = "aho-corasick-multi-pattern-search"
        limit = "$($Limit * 5)"
        caseSensitive = "false"
    }

Invoke-DemoPost `
    -Name "Multi-pattern compare" `
    -Path "/api/search/patterns/compare" `
    -Body @{
        patterns = "configuration`ntheme`nplugin`nnavigation"
        limit = "$($Limit * 5)"
        caseSensitive = "false"
    }

Invoke-DemoPost `
    -Name "Context / KWIC search" `
    -Path "/api/search/context" `
    -Body @{
        query = "configuration"
        algorithmId = "boyer-moore-exact-search"
        limit = "$($Limit * 5)"
        contextWords = "$ContextWords"
        caseSensitive = "false"
    }

Invoke-DemoPost `
    -Name "Similarity search: SimHash" `
    -Path "/api/search/similar" `
    -Body @{
        algorithmId = "simhash-document-similarity"
        minScore = "$MinSimilarityScore"
        limit = "$($Limit * 5)"
    }

Invoke-DemoPost `
    -Name "Similarity compare" `
    -Path "/api/search/similar/compare" `
    -Body @{
        minScore = "$MinSimilarityScore"
        limit = "$($Limit * 5)"
    }

Invoke-DemoPost `
    -Name "Corpus statistics: sketches" `
    -Path "/api/statistics/corpus" `
    -Body @{
        algorithmId = "sketch-corpus-statistics"
        topTerms = "$TopTerms"
    }

Invoke-DemoPost `
    -Name "Corpus statistics compare" `
    -Path "/api/statistics/corpus/compare" `
    -Body @{
        topTerms = "$TopTerms"
    }

Invoke-DemoPost `
    -Name "Vector search: hashing vector" `
    -Path "/api/search/vector" `
    -Body @{
        query = "how to configure plugins"
        algorithmId = "hashing-vector-search"
        limit = "$($Limit * 2)"
    }

Invoke-DemoPost `
    -Name "Vector search compare" `
    -Path "/api/search/vector/compare" `
    -Body @{
        query = "how to configure plugins"
        limit = "$($Limit * 2)"
    }
