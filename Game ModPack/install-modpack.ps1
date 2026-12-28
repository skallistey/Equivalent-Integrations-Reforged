param(
    [string]$ModsDirectory = (Join-Path $PSScriptRoot 'mods'),
    [switch]$Force
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
if ($PSVersionTable.PSVersion.Major -lt 5) { throw 'PowerShell 5.1 or newer is required.' }
try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 } catch {}

$manifestPath = Join-Path $PSScriptRoot 'modpack.json'
if (-not (Test-Path -LiteralPath $manifestPath -PathType Leaf)) { throw "modpack.json was not found: $manifestPath" }
$manifest = Get-Content -LiteralPath $manifestPath -Raw | ConvertFrom-Json
if ($manifest.schemaVersion -ne 2) { throw "Unsupported modpack.json schemaVersion: $($manifest.schemaVersion)" }
if ($manifest.minecraft.version -ne '1.18.2' -or $manifest.minecraft.modLoader -ne 'Forge') {
    throw 'This installer only supports Minecraft 1.18.2 Forge.'
}

New-Item -ItemType Directory -Force -Path $ModsDirectory | Out-Null
$ModsDirectory = (Resolve-Path -LiteralPath $ModsDirectory).Path
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

function Get-JarModId {
    param([string]$Path)
    $zip = [System.IO.Compression.ZipFile]::OpenRead($Path)
    try {
        $entry = $zip.GetEntry('META-INF/mods.toml')
        if ($null -eq $entry) { throw "Not a Forge mod JAR (META-INF/mods.toml missing): $Path" }
        $reader = New-Object System.IO.StreamReader($entry.Open())
        try { $toml = $reader.ReadToEnd() } finally { $reader.Dispose() }
        $match = [regex]::Match($toml, '(?m)^\s*modId\s*=\s*"([^"]+)"')
        if (-not $match.Success) { throw "Could not read modId from $Path" }
        return $match.Groups[1].Value
    } finally { $zip.Dispose() }
}

function Test-ModJar {
    param([string]$Path,[string]$ExpectedModId)
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { return $false }
    if ((Get-Item -LiteralPath $Path).Length -lt 20KB) { throw "Downloaded file is unexpectedly small: $Path" }
    $actual = Get-JarModId -Path $Path
    if ($actual -ne $ExpectedModId) { throw "Wrong mod in $Path. Expected '$ExpectedModId', found '$actual'." }
    return $true
}

function Get-DownloadUrl {
    param($Mod)
    if ($Mod.source.type -eq 'curseforge') {
        return "https://www.curseforge.com/api/v1/mods/$($Mod.source.projectId)/files/$($Mod.source.fileId)/download"
    }
    if ($Mod.source.type -eq 'githubRaw') { return [string]$Mod.source.url }
    throw "Unsupported download source '$($Mod.source.type)' for $($Mod.name)."
}

$installed = @()
$failed = @()
foreach ($mod in $manifest.mods) {
    $destination = Join-Path $ModsDirectory $mod.expectedFile
    $tempPath = "$destination.download"
    try {
        if ((Test-Path -LiteralPath $destination) -and -not $Force) {
            try {
                if (Test-ModJar -Path $destination -ExpectedModId $mod.modId) {
                    Write-Host "[OK] $($mod.name) already present and verified." -ForegroundColor Green
                    $installed += $mod
                    continue
                }
            } catch {
                Write-Warning "Existing $($mod.name) file is invalid; downloading a fresh copy."
                Remove-Item -LiteralPath $destination -Force
            }
        }

        $duplicates = @()
        foreach ($candidate in Get-ChildItem -LiteralPath $ModsDirectory -Filter '*.jar' -File) {
            if ($candidate.FullName -eq $destination) { continue }
            try {
                if ((Get-JarModId -Path $candidate.FullName) -eq $mod.modId) { $duplicates += $candidate }
            } catch { Write-Warning "Skipping unrecognized JAR: $($candidate.Name)" }
        }
        if ($duplicates.Count -gt 0) {
            $backupDir = Join-Path $ModsDirectory 'backup-before-modpack-update'
            New-Item -ItemType Directory -Force -Path $backupDir | Out-Null
            foreach ($duplicate in $duplicates) {
                $backupPath = Join-Path $backupDir $duplicate.Name
                if (Test-Path -LiteralPath $backupPath) {
                    $backupPath = Join-Path $backupDir ("{0}.{1}.bak" -f $duplicate.BaseName,(Get-Date -Format 'yyyyMMdd-HHmmss'))
                }
                Move-Item -LiteralPath $duplicate.FullName -Destination $backupPath
                Write-Host "Backed up previous $($mod.name): $($duplicate.Name)"
            }
        }

        Write-Host "Downloading $($mod.name) $($mod.version)..."
        if (Test-Path -LiteralPath $tempPath) { Remove-Item -LiteralPath $tempPath -Force }
        Invoke-WebRequest -Uri (Get-DownloadUrl -Mod $mod) -OutFile $tempPath -MaximumRedirection 10 -UseBasicParsing
        if (-not (Test-ModJar -Path $tempPath -ExpectedModId $mod.modId)) { throw 'Downloaded JAR failed validation.' }
        if (Test-Path -LiteralPath $destination) { Remove-Item -LiteralPath $destination -Force }
        Move-Item -LiteralPath $tempPath -Destination $destination
        Write-Host "[OK] Installed $($mod.name)." -ForegroundColor Green
        $installed += $mod
    } catch {
        if (Test-Path -LiteralPath $tempPath) { Remove-Item -LiteralPath $tempPath -Force }
        Write-Warning "Failed to install $($mod.name): $($_.Exception.Message)"
        $failed += $mod
    }
}

Write-Host ''
Write-Host "Verified: $($installed.Count) / $($manifest.mods.Count)" -ForegroundColor Cyan
foreach ($mod in $installed) { Write-Host ("  + {0} ({1})" -f $mod.name,$mod.version) }
if ($failed.Count -gt 0) {
    Write-Host 'Some mods failed to install; inspect the errors above.' -ForegroundColor Red
    foreach ($mod in $failed) { Write-Host ("  - {0}: {1}" -f $mod.name,$mod.source.downloadPage) }
    exit 1
}
Write-Host "All $($installed.Count) JARs passed archive and modId validation." -ForegroundColor Green
Write-Host "Mods directory: $ModsDirectory"
Write-Host 'Copy these JARs into the mods folder of your Minecraft 1.18.2 / Forge 40.3.0 profile.'
