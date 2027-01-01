# Factoriocraft Essentials — Build Script (PowerShell)
# Sets JAVA_HOME to JDK 25 and builds the mod jar

$ErrorActionPreference = "Stop"

# Detect script directory so it works from anywhere
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
Set-Location $scriptDir

# Set JAVA_HOME to JDK 25 (Gradle 9.8.1 needs JVM 17+; Java 8 may be first on PATH)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.2"
$env:PATH = "C:\Program Files\Java\jdk-25.0.2\bin;" + $env:PATH

Write-Host "Building Factoriocraft Essentials..." -ForegroundColor Cyan
Write-Host "JAVA_HOME: $env:JAVA_HOME" -ForegroundColor Gray

# Build the jar (disable configuration cache to pick up code changes)
./gradlew jar --no-configuration-cache

if ($LASTEXITCODE -eq 0) {
    Write-Host "Build succeeded!" -ForegroundColor Green
    Get-ChildItem -Path "build/libs" -Filter "fce-*.jar" | ForEach-Object {
        Write-Host "Jar: build/libs\$($_.Name)" -ForegroundColor Green
    }
} else {
    Write-Host "Build failed!" -ForegroundColor Red
    exit 1
}
