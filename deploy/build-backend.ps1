param(
  [switch]$SkipTests
)

$ErrorActionPreference = "Stop"

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$backendPath = Join-Path $projectRoot "backend"
$mavenWrapper = Join-Path $backendPath "mvnw.cmd"

if (-not (Test-Path $mavenWrapper)) {
  throw "Cannot find backend Maven wrapper: $mavenWrapper"
}

$mavenArgs = @("clean", "package")
if ($SkipTests) {
  $mavenArgs += "-DskipTests"
}

Push-Location $backendPath
try {
  & $mavenWrapper @mavenArgs
  if ($LASTEXITCODE -ne 0) {
    throw "Backend Maven package failed with exit code $LASTEXITCODE"
  }
}
finally {
  Pop-Location
}

$jar =
  Get-ChildItem -Path (Join-Path $backendPath "target") -Filter "*.jar" |
  Sort-Object LastWriteTime -Descending |
  Select-Object -First 1

if ($null -eq $jar) {
  throw "Backend package finished but no jar was found under backend/target."
}

Write-Host "Backend JAR ready: backend/target/$($jar.Name)" -ForegroundColor Green
