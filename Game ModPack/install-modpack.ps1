param(
    [string]$ModsDirectory = (Join-Path $PSScriptRoot 'mods')
)

$ErrorActionPreference = 'Stop'
$projectEFile = 'ProjectE-1.18.2-PE1.0.2.jar'
$projectEPath = Join-Path $ModsDirectory $projectEFile
$downloadUrls = @(
    'https://www.curseforge.com/api/v1/mods/226410/files/4860857/download',
    'https://www.curseforge.com/minecraft/mc-mods/projecte/files/4860857/download'
)

New-Item -ItemType Directory -Force -Path $ModsDirectory | Out-Null

if (Test-Path $projectEPath) {
    Write-Host "ProjectE already exists: $projectEPath" -ForegroundColor Green
    exit 0
}

$tempPath = "$projectEPath.download"
$downloaded = $false
foreach ($url in $downloadUrls) {
    try {
        Write-Host 'Downloading ProjectE PE1.0.2 from CurseForge...'
        Invoke-WebRequest -Uri $url -OutFile $tempPath -MaximumRedirection 10 -UseBasicParsing
        if ((Get-Item $tempPath).Length -lt 500KB) {
            throw 'Downloaded file is unexpectedly small; it may be an HTML error page.'
        }

        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $archive = [System.IO.Compression.ZipFile]::OpenRead($tempPath)
        try {
            $hasModsToml = $archive.Entries | Where-Object { $_.FullName -eq 'META-INF/mods.toml' }
            if (-not $hasModsToml) {
                throw 'Downloaded file is not a valid Forge mod JAR (META-INF/mods.toml is missing).'
            }
        }
        finally {
            $archive.Dispose()
        }

        Move-Item -Force $tempPath $projectEPath
        $downloaded = $true
        break
    }
    catch {
        Write-Warning $_.Exception.Message
        if (Test-Path $tempPath) { Remove-Item -Force $tempPath }
    }
}

if (-not $downloaded) {
    Write-Host ''
    Write-Host 'Automatic download failed. Download the exact ProjectE file from:' -ForegroundColor Yellow
    Write-Host 'https://www.curseforge.com/minecraft/mc-mods/projecte/files/4860857'
    Write-Host "Save it as: $projectEPath"
    exit 1
}

Write-Host "ProjectE downloaded into: $projectEPath" -ForegroundColor Green
Write-Host 'Copy all JAR files from this mods folder into your .minecraft\mods folder.'
