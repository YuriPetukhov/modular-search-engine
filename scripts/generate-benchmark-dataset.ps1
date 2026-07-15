param(
    [Parameter(Mandatory = $true)]
    [ValidateRange(1, 10000000)]
    [int]$DocumentCount,

    [Parameter(Mandatory = $true)]
    [string]$OutputPath,

    [ValidateRange(1, 10000)]
    [int]$TermsPerDocument = 60,

    [ValidateRange(1, 1000000)]
    [int]$VocabularySize = 2000
)

$ErrorActionPreference = "Stop"

$fullOutputPath = [System.IO.Path]::GetFullPath($OutputPath)
$outputDirectory = [System.IO.Path]::GetDirectoryName($fullOutputPath)

if (-not [string]::IsNullOrWhiteSpace($outputDirectory)) {
    [System.IO.Directory]::CreateDirectory($outputDirectory) | Out-Null
}

$utf8WithoutBom = New-Object System.Text.UTF8Encoding($false)
$writer = New-Object System.IO.StreamWriter(
    $fullOutputPath,
    $false,
    $utf8WithoutBom,
    1048576
)

try {
    $writer.WriteLine("# document-id<TAB>text")

    for ($documentIndex = 0; $documentIndex -lt $DocumentCount; $documentIndex++) {
        $builder = New-Object System.Text.StringBuilder

        for ($termIndex = 0; $termIndex -lt $TermsPerDocument; $termIndex++) {
            if ($termIndex -gt 0) {
                [void]$builder.Append(' ')
            }

            $termNumber = (
                $documentIndex * 31 + $termIndex * 17
            ) % $VocabularySize

            [void]$builder.Append("term")
            [void]$builder.Append($termNumber)
        }

        $writer.Write("doc-")
        $writer.Write($documentIndex)
        $writer.Write("`t")
        $writer.WriteLine($builder.ToString())

        if (($documentIndex + 1) % 10000 -eq 0) {
            Write-Host "Generated $($documentIndex + 1) / $DocumentCount documents"
        }
    }
}
finally {
    $writer.Dispose()
}

$fileInfo = Get-Item $fullOutputPath
Write-Host "Dataset generated successfully."
Write-Host "Path: $fullOutputPath"
Write-Host "Documents: $DocumentCount"
Write-Host "Size: $([Math]::Round($fileInfo.Length / 1MB, 2)) MB"
