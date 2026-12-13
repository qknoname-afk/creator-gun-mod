<#
.SYNOPSIS
Creates a local Minecraft 26.4 Resource Pack by extracting textures/sounds from a user's
own legally downloaded official Create Aeronautics Modrinth JAR without redistributing ARR assets.
#>
param(
    [Parameter(Mandatory=$true)][string]$OfficialJarPath,
    [string]$OutputPackDir = "$PSScriptRoot\..\build\create-aeronautics-original-assets-pack"
)

if (-not (Test-Path $OfficialJarPath)) {
    throw "Official JAR not found: $OfficialJarPath"
}

Add-Type -AssemblyName System.IO.Compression.FileSystem
New-Item -ItemType Directory -Force -Path $OutputPackDir | Out-Null

$packMeta = @{
    pack = @{
        pack_format = 64
        description = "Local Create Aeronautics Original Asset Overlay (Personal Use Only)"
    }
} | ConvertTo-Json -Depth 4
Set-Content -Path (Join-Path $OutputPackDir "pack.mcmeta") -Value $packMeta -Encoding UTF8

$zip = [System.IO.Compression.ZipFile]::OpenRead($OfficialJarPath)
try {
    $copied = 0
    foreach ($entry in $zip.Entries) {
        if ($entry.FullName -match "^assets/(aeronautics|offroad|simulated)/(textures|sounds)/") {
            $rel = $entry.FullName -replace "^assets/(aeronautics|offroad|simulated)/", "assets/create_aeronautics/"
            $dst = Join-Path $OutputPackDir $rel
            if (-not [string]::IsNullOrEmpty($entry.Name)) {
                New-Item -ItemType Directory -Force -Path (Split-Path $dst -Parent) | Out-Null
                [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $dst, $true)
                $copied++
            }
        }
    }
    Write-Host "Extracted $copied personal-use asset files into $OutputPackDir"
} finally {
    $zip.Dispose()
}
