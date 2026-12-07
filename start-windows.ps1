<#
.SYNOPSIS
  Starts the WebToApp build server natively on Windows (no Docker).

.DESCRIPTION
  Finds Node.js 22.13+, a JDK 17-22 (Android Studio's bundled JBR works) and the Android SDK
  (%LOCALAPPDATA%\Android\Sdk by default), installs npm packages, compiles the TypeScript server
  and runs it on http://0.0.0.0:<Port>. Phones on the same Wi-Fi use http://<PC-LAN-IP>:<Port>.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\start-windows.ps1
.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\start-windows.ps1 -Port 3000 -OpenFirewall   # run as Administrator once
#>
[CmdletBinding()]
param(
    [int]$Port = 3000,
    [string]$AndroidHome = "",
    [string]$JavaHome = "",
    # Short path on purpose: Gradle on Windows breaks past 260-char paths.
    [string]$DataDir = "C:\w2a",
    [int]$Workers = 1,
    [switch]$InstallSdkPackages,
    [switch]$OpenFirewall,
    [switch]$Rebuild
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Server = Join-Path $Root "server"
$Template = Join-Path $Root "template"

function Info([string]$m) { Write-Host "[w2a] $m" -ForegroundColor Cyan }
function Warn([string]$m) { Write-Host "[w2a] $m" -ForegroundColor Yellow }
function Fail([string]$m) { Write-Host "[w2a] $m" -ForegroundColor Red; exit 1 }

# ---------------------------------------------------------------- Node.js
if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
    Fail "Node.js not found. Install Node.js 22 LTS (22.13 or newer): winget install OpenJS.NodeJS.LTS  (or https://nodejs.org)"
}
$nodeVersion = (& node -p "process.versions.node").Trim()
$nv = $nodeVersion.Split('.') | ForEach-Object { [int]$_ }
if ($nv[0] -lt 22 -or ($nv[0] -eq 22 -and $nv[1] -lt 13)) {
    Fail "Node $nodeVersion is too old. Need 22.13+ (the server uses Node's built-in SQLite)."
}
Info "Node.js $nodeVersion"

# ---------------------------------------------------------------- JDK
function Get-JavaMajor([string]$jhome) {
    if (-not $jhome) { return 0 }
    if (-not (Test-Path (Join-Path $jhome "bin\keytool.exe"))) { return 0 }
    $release = Join-Path $jhome "release"
    if (Test-Path $release) {
        $line = Select-String -Path $release -Pattern '^JAVA_VERSION="([0-9]+)' | Select-Object -First 1
        if ($line) {
            $v = [int]$line.Matches[0].Groups[1].Value
            if ($v -eq 1) { return 8 }
            return $v
        }
    }
    return 17 # has keytool but no release file: assume modern
}

$javaCandidates = @($JavaHome, $env:JAVA_HOME,
    "C:\Program Files\Android\Android Studio\jbr",
    (Join-Path $env:LOCALAPPDATA "Programs\Android Studio\jbr"))
foreach ($pattern in @("C:\Program Files\Eclipse Adoptium\jdk-*", "C:\Program Files\Microsoft\jdk-*", "C:\Program Files\Java\jdk-*", "C:\Program Files\Zulu\zulu-*")) {
    $javaCandidates += (Get-ChildItem -Path $pattern -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { $_.FullName })
}
$selectedJava = $null
foreach ($c in $javaCandidates) {
    if (-not $c) { continue }
    $major = Get-JavaMajor $c
    if ($major -ge 17 -and $major -le 22) { $selectedJava = $c; break }
    if ($major -gt 0) { Warn "Skipping JDK $major at $c (Gradle 8.9 needs JDK 17-22)" }
}
if (-not $selectedJava) {
    Fail "No JDK 17-22 found. Install Android Studio (bundled JBR) or: winget install EclipseAdoptium.Temurin.21.JDK  - or pass -JavaHome <path>"
}
Info "JDK: $selectedJava (Java $(Get-JavaMajor $selectedJava))"

# ---------------------------------------------------------------- Android SDK
$sdkCandidates = @($AndroidHome, $env:ANDROID_HOME, $env:ANDROID_SDK_ROOT, (Join-Path $env:LOCALAPPDATA "Android\Sdk"))
$selectedSdk = $null
foreach ($c in $sdkCandidates) {
    if ($c -and (Test-Path (Join-Path $c "platforms"))) { $selectedSdk = $c; break }
}
if (-not $selectedSdk) {
    Fail "Android SDK not found. Open Android Studio > Settings > Languages & Frameworks > Android SDK, install it, or pass -AndroidHome <path>."
}
Info "Android SDK: $selectedSdk"

$needPlatform = -not (Test-Path (Join-Path $selectedSdk "platforms\android-35"))
$needBuildTools = -not (Get-ChildItem (Join-Path $selectedSdk "build-tools") -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -like "3[4-9].*" })
if ($needPlatform -or $needBuildTools) {
    $sdkmanager = Get-ChildItem -Path (Join-Path $selectedSdk "cmdline-tools") -Filter sdkmanager.bat -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
    $packages = '"platforms;android-35" "build-tools;35.0.0" "platform-tools"'
    if ($InstallSdkPackages -and $sdkmanager) {
        Info "Installing SDK packages: $packages"
        $env:JAVA_HOME = $selectedJava
        cmd /c "echo y| `"$($sdkmanager.FullName)`" --licenses >nul & `"$($sdkmanager.FullName)`" $packages"
    } else {
        Warn "Missing SDK packages (android-35 platform and/or build-tools 34+)."
        Warn "Install them in Android Studio > SDK Manager, or re-run with -InstallSdkPackages (needs 'Android SDK Command-line Tools' installed)."
        Warn "Gradle will also try to download them automatically during the first build if licenses are accepted."
    }
}

# ---------------------------------------------------------------- Template + server build
if (-not (Test-Path (Join-Path $Template "app\build.gradle.kts"))) { Fail "Template project missing: $Template" }
Set-Location $Server

if (-not (Test-Path ".env")) {
    $key = ([guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N"))
    @(
        "# Created by start-windows.ps1. Real environment variables win over this file.",
        "ADMIN_API_KEY=$key",
        "REGISTRATION_SECRET=",
        "BUILD_TIMEOUT_MIN=30",
        "GRADLE_DAEMON=true"
    ) | Set-Content -Encoding ASCII ".env"
    Info "Created server\.env with a random ADMIN_API_KEY (use it with curl: -H `"X-API-Key: $key`")"
}

if ($Rebuild -or -not (Test-Path "node_modules")) {
    Info "Installing npm packages (npm ci) ..."
    & npm.cmd ci
    if ($LASTEXITCODE -ne 0) { Fail "npm ci failed" }
}
if ($Rebuild -or -not (Test-Path "dist\index.js")) {
    Info "Compiling the server (npm run build) ..."
    & npm.cmd run build
    if ($LASTEXITCODE -ne 0) { Fail "TypeScript build failed" }
}

# ---------------------------------------------------------------- Firewall
if ($OpenFirewall) {
    $isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
    if ($isAdmin) {
        $name = "WebToApp Build Server ($Port)"
        if (-not (Get-NetFirewallRule -DisplayName $name -ErrorAction SilentlyContinue)) {
            New-NetFirewallRule -DisplayName $name -Direction Inbound -Protocol TCP -LocalPort $Port -Action Allow -Profile Private | Out-Null
            Info "Firewall rule added: $name (Private networks)"
        }
    } else {
        Warn "-OpenFirewall needs an Administrator PowerShell. Skipping."
    }
} else {
    Warn "If the phone can't connect, allow port $Port once (Admin PowerShell):"
    Warn "  New-NetFirewallRule -DisplayName 'WebToApp Build Server' -Direction Inbound -Protocol TCP -LocalPort $Port -Action Allow -Profile Private"
}

# ---------------------------------------------------------------- Run
New-Item -ItemType Directory -Force -Path $DataDir | Out-Null
$env:PORT = "$Port"
$env:HOST = "0.0.0.0"
$env:JAVA_HOME = $selectedJava
$env:ANDROID_HOME = $selectedSdk
$env:ANDROID_SDK_ROOT = $selectedSdk
$env:DATA_DIR = $DataDir
$env:TEMPLATE_DIR = $Template
$env:WORKERS = "$Workers"
$env:Path = (Join-Path $selectedJava "bin") + ";" + $env:Path

$ips = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
    Where-Object { $_.IPAddress -notlike "127.*" -and $_.IPAddress -notlike "169.254.*" } |
    ForEach-Object { "http://$($_.IPAddress):$Port" }
Info "Data folder: $DataDir"
if ($ips) { Info ("In the phone app (Settings > Server URL) use one of: " + ($ips -join "  ")) }
Info "Starting server. Press Ctrl+C to stop."
& node --disable-warning=ExperimentalWarning dist\index.js
