param(
    [string]$Distro = "Ubuntu-22.04"
)

$ErrorActionPreference = "Stop"

Write-Host "Using WSL distro: $Distro" -ForegroundColor Cyan

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$backendPath = Join-Path $projectRoot "backend"
$wslBackendPath = "/mnt/" + $backendPath.Substring(0,1).ToLower() + $backendPath.Substring(2).Replace('\','/')

$command = "set -e; cd '$wslBackendPath'; export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64; /usr/lib/jvm/java-17-openjdk-amd64/bin/java -version; /usr/bin/mvn -q -DskipTests package; ls -lh target/*.jar"

wsl -u root -d $Distro bash -lc $command

if ($LASTEXITCODE -ne 0) {
    throw 'WSL backend build failed.'
}

Write-Host "Backend JAR build completed." -ForegroundColor Green
