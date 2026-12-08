param(
    [string]$ListingUrl = 'http://localhost:8081/api-docs',
    [string]$BookingUrl = 'http://localhost:8082/api-docs',
    [string]$CommunicationUrl = 'http://localhost:8083/api-docs',
    [string]$UserUrl = 'http://localhost:8084/api-docs'
)

$ErrorActionPreference = 'Stop'
$specifications = [ordered]@{
    listing = $ListingUrl
    booking = $BookingUrl
    communication = $CommunicationUrl
    user = $UserUrl
}
$documents = [ordered]@{}

foreach ($specification in $specifications.GetEnumerator()) {
    $response = Invoke-WebRequest -Uri $specification.Value -UseBasicParsing -TimeoutSec 30
    $json = [System.Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray())
    $document = ConvertFrom-Json -InputObject $json
    if ($document.openapi -notmatch '^3\.1\.' -or -not $document.paths) {
        throw "Expected an OpenAPI 3.1 document with paths at $($specification.Value)."
    }
    $documents[$specification.Key] = $json.TrimEnd()
}

$outputDirectory = Join-Path (Split-Path -Parent $PSScriptRoot) 'docs/assets/openapi'
New-Item -ItemType Directory -Path $outputDirectory -Force | Out-Null
foreach ($document in $documents.GetEnumerator()) {
    $filePath = Join-Path $outputDirectory "$($document.Key).json"
    [System.IO.File]::WriteAllText($filePath, $document.Value + "`n")
    Write-Output $filePath
}
