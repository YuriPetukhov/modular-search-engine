param(
    [Parameter(Mandatory = $true)]
    [ValidateScript({ Test-Path $_ -PathType Leaf })]
    [string]$InputPath,

    [Parameter(Mandatory = $true)]
    [string]$OutputPath,

    [char]$Delimiter = ',',

    [switch]$IncludeTitle
)

$ErrorActionPreference = "Stop"

function Get-HeaderMap {
    param([object]$SampleRow)

    $map = @{}
    foreach ($property in $SampleRow.PSObject.Properties) {
        $normalized = $property.Name.Trim().ToLowerInvariant()
        $map[$normalized] = $property.Name
    }
    return $map
}

function Find-Header {
    param(
        [hashtable]$HeaderMap,
        [string[]]$Candidates
    )

    foreach ($candidate in $Candidates) {
        $normalized = $candidate.ToLowerInvariant()
        if ($HeaderMap.ContainsKey($normalized)) {
            return $HeaderMap[$normalized]
        }
    }
    return $null
}

function Normalize-Text {
    param([AllowNull()][string]$Value)

    if ([string]::IsNullOrWhiteSpace($Value)) {
        return ""
    }

    return (
        $Value `
            -replace "[`t`r`n]+", " " `
            -replace "\s{2,}", " "
    ).Trim()
}

function Get-StableTextId {
    param([string]$Text)

    $sha256 = [System.Security.Cryptography.SHA256]::Create()
    try {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($Text)
        $hash = $sha256.ComputeHash($bytes)
        $hex = ([System.BitConverter]::ToString($hash) -replace "-", "").ToLowerInvariant()
        return "wiki-$($hex.Substring(0, 24))"
    }
    finally {
        $sha256.Dispose()
    }
}

function Write-Document {
    param(
        [System.IO.StreamWriter]$Writer,
        [System.Collections.Generic.HashSet[string]]$SeenIds,
        [AllowNull()][string]$RawId,
        [AllowNull()][string]$RawTitle,
        [AllowNull()][string]$RawText
    )

    $text = Normalize-Text $RawText
    if ([string]::IsNullOrWhiteSpace($text)) {
        return $false
    }

    $title = Normalize-Text $RawTitle
    if ($IncludeTitle -and -not [string]::IsNullOrWhiteSpace($title)) {
        $text = "$title $text"
    }

    $id = Normalize-Text $RawId
    if ([string]::IsNullOrWhiteSpace($id)) {
        $id = Get-StableTextId $text
    }

    $id = $id -replace "[`t`r`n]+", "-"
    $id = $id.Trim()

    if (-not $SeenIds.Add($id)) {
        return $false
    }

    $Writer.Write($id)
    $Writer.Write("`t")
    $Writer.WriteLine($text)
    return $true
}

$resolvedInputPath = (Resolve-Path $InputPath).Path
$resolvedOutputPath = [System.IO.Path]::GetFullPath($OutputPath)
$outputDirectory = [System.IO.Path]::GetDirectoryName($resolvedOutputPath)

if (-not [string]::IsNullOrWhiteSpace($outputDirectory)) {
    [System.IO.Directory]::CreateDirectory($outputDirectory) | Out-Null
}

$sample = Import-Csv `
    -Path $resolvedInputPath `
    -Delimiter $Delimiter `
    -Encoding UTF8 |
    Select-Object -First 1

if ($null -eq $sample) {
    throw "CSV file is empty: $resolvedInputPath"
}

$headers = Get-HeaderMap $sample

$singleId = Find-Header $headers @(
    "id", "document_id", "doc_id", "article_id", "page_id"
)
$singleText = Find-Header $headers @(
    "text", "content", "body", "article", "document"
)
$singleTitle = Find-Header $headers @(
    "title", "name", "heading"
)

$leftId = Find-Header $headers @(
    "id1", "id_1", "doc1_id", "document1_id",
    "left_id", "first_id", "source_id", "a_id"
)
$leftText = Find-Header $headers @(
    "text1", "text_1", "doc1_text", "document1_text",
    "left_text", "first_text", "source_text", "a_text"
)
$leftTitle = Find-Header $headers @(
    "title1", "title_1", "doc1_title", "left_title",
    "first_title", "source_title", "a_title"
)

$rightId = Find-Header $headers @(
    "id2", "id_2", "doc2_id", "document2_id",
    "right_id", "second_id", "target_id", "b_id"
)
$rightText = Find-Header $headers @(
    "text2", "text_2", "doc2_text", "document2_text",
    "right_text", "second_text", "target_text", "b_text"
)
$rightTitle = Find-Header $headers @(
    "title2", "title_2", "doc2_title", "right_title",
    "second_title", "target_title", "b_title"
)

$mode = $null
if ($singleText) {
    $mode = "single"
}
elseif ($leftText -and $rightText) {
    $mode = "pairs"
}
else {
    $available = ($headers.Keys | Sort-Object) -join ", "
    throw @"
Could not detect document columns.

Available headers:
$available

Supported single-document examples:
  id,text
  document_id,content
  article_id,title,body

Supported pair examples:
  id1,text1,id2,text2
  left_id,left_text,right_id,right_text
  source_id,source_text,target_id,target_text
"@
}

Write-Host "Input:  $resolvedInputPath"
Write-Host "Output: $resolvedOutputPath"
Write-Host "Mode:   $mode"

if ($mode -eq "single") {
    Write-Host "ID column:    $singleId"
    Write-Host "Title column: $singleTitle"
    Write-Host "Text column:  $singleText"
}
else {
    Write-Host "Left:  id=$leftId title=$leftTitle text=$leftText"
    Write-Host "Right: id=$rightId title=$rightTitle text=$rightText"
}

$utf8WithoutBom = New-Object System.Text.UTF8Encoding($false)
$writer = New-Object System.IO.StreamWriter(
    $resolvedOutputPath,
    $false,
    $utf8WithoutBom,
    1048576
)

$seenIds = New-Object "System.Collections.Generic.HashSet[string]" (
    [System.StringComparer]::Ordinal
)

$rowCount = 0
$writtenCount = 0
$skippedCount = 0

try {
    $writer.WriteLine("# document-id<TAB>text")

    Import-Csv `
        -Path $resolvedInputPath `
        -Delimiter $Delimiter `
        -Encoding UTF8 |
    ForEach-Object {
        $rowCount++

        if ($mode -eq "single") {
            $written = Write-Document `
                -Writer $writer `
                -SeenIds $seenIds `
                -RawId $(if ($singleId) { $_.$singleId } else { $null }) `
                -RawTitle $(if ($singleTitle) { $_.$singleTitle } else { $null }) `
                -RawText $_.$singleText

            if ($written) {
                $writtenCount++
            }
            else {
                $skippedCount++
            }
        }
        else {
            $leftWritten = Write-Document `
                -Writer $writer `
                -SeenIds $seenIds `
                -RawId $(if ($leftId) { $_.$leftId } else { $null }) `
                -RawTitle $(if ($leftTitle) { $_.$leftTitle } else { $null }) `
                -RawText $_.$leftText

            $rightWritten = Write-Document `
                -Writer $writer `
                -SeenIds $seenIds `
                -RawId $(if ($rightId) { $_.$rightId } else { $null }) `
                -RawTitle $(if ($rightTitle) { $_.$rightTitle } else { $null }) `
                -RawText $_.$rightText

            if ($leftWritten) {
                $writtenCount++
            }
            else {
                $skippedCount++
            }

            if ($rightWritten) {
                $writtenCount++
            }
            else {
                $skippedCount++
            }
        }

        if ($rowCount % 10000 -eq 0) {
            Write-Host "Processed rows: $rowCount; documents written: $writtenCount"
        }
    }
}
finally {
    $writer.Dispose()
}

$fileInfo = Get-Item $resolvedOutputPath

Write-Host ""
Write-Host "Conversion completed."
Write-Host "CSV rows:          $rowCount"
Write-Host "Documents written: $writtenCount"
Write-Host "Skipped/duplicate: $skippedCount"
Write-Host "TSV size:          $([Math]::Round($fileInfo.Length / 1MB, 2)) MB"
