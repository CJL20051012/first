param(
  [string]$EnvFile = ".env.production"
)

$ErrorActionPreference = "Stop"

function Add-Check {
  param(
    [System.Collections.Generic.List[object]]$Checks,
    [string]$Name,
    [bool]$Passed,
    [string]$Detail
  )

  $Checks.Add(
    [pscustomobject]@{
      Name = $Name
      Passed = $Passed
      Detail = $Detail
    }
  ) | Out-Null
}

function Get-EnvMap {
  param([string]$Path)

  $map = @{}
  Get-Content $Path | ForEach-Object {
    $line = $_.Trim()
    if (-not $line -or $line.StartsWith("#")) {
      return
    }
    $parts = $line -split "=", 2
    if ($parts.Count -eq 2) {
      $map[$parts[0].Trim()] = $parts[1]
    }
  }
  return $map
}

function Test-PortAvailable {
  param([int]$Port)

  try {
    $result = Test-NetConnection 127.0.0.1 -Port $Port -WarningAction SilentlyContinue
    return $result.TcpTestSucceeded
  } catch {
    return $false
  }
}

function Get-EnvValueOrDefault {
  param(
    [hashtable]$Map,
    [string]$Key,
    [string]$DefaultValue
  )

  $value = $Map[$Key]
  if ([string]::IsNullOrWhiteSpace($value)) {
    return $DefaultValue
  }
  return $value
}

$checks = [System.Collections.Generic.List[object]]::new()
$runningServices = @()

if (-not (Test-Path $EnvFile)) {
  Add-Check $checks "env_file" $false "missing $EnvFile"
  $checks | Format-Table -AutoSize
  exit 1
}

$envMap = Get-EnvMap -Path $EnvFile
Add-Check $checks "env_file" $true $EnvFile

try {
  docker version | Out-Null
  Add-Check $checks "docker_engine" $true "running"
  try {
    $runningServices = @(docker compose ps --services --filter status=running)
  } catch {
    $runningServices = @()
  }
} catch {
  Add-Check $checks "docker_engine" $false "docker engine not available"
}

$requiredKeys = @(
  "SPRING_PROFILES_ACTIVE",
  "APP_DATA_MODE",
  "MYSQL_DATABASE",
  "MYSQL_USER",
  "MYSQL_PASSWORD",
  "MYSQL_ROOT_PASSWORD",
  "BACKEND_PORT",
  "FRONTEND_PORT",
  "JWT_SECRET",
  "AKSHARE_PYTHON_COMMAND"
)

foreach ($key in $requiredKeys) {
  $value = $envMap[$key]
  Add-Check $checks ("env_" + $key) (-not [string]::IsNullOrWhiteSpace($value)) $(if ($null -eq $value) { "" } else { $value })
}

$placeholderWarnings = @(
  @{ Key = "MYSQL_PASSWORD"; Bad = "change-me" },
  @{ Key = "MYSQL_ROOT_PASSWORD"; Bad = "change-root-password" },
  @{ Key = "JWT_SECRET"; Bad = "replace-with-a-long-random-secret-at-least-32-bytes" }
)

foreach ($rule in $placeholderWarnings) {
  $value = $envMap[$rule.Key]
  $ok = $value -and $value -ne $rule.Bad
  Add-Check $checks ("secret_" + $rule.Key) $ok $(if ($ok) { "configured" } else { "still placeholder" })
}

$backendPort = [int](Get-EnvValueOrDefault -Map $envMap -Key "BACKEND_PORT" -DefaultValue "8080")
$frontendPort = [int](Get-EnvValueOrDefault -Map $envMap -Key "FRONTEND_PORT" -DefaultValue "8088")
$mysqlPort = [int](Get-EnvValueOrDefault -Map $envMap -Key "MYSQL_PORT" -DefaultValue "3306")
$redisPort = [int](Get-EnvValueOrDefault -Map $envMap -Key "REDIS_PUBLIC_PORT" -DefaultValue "6379")

function Add-PortCheck {
  param(
    [System.Collections.Generic.List[object]]$Checks,
    [string[]]$RunningServices,
    [string]$ServiceName,
    [int]$Port
  )

  if ($RunningServices -contains $ServiceName) {
    Add-Check $Checks ("port_" + $ServiceName + "_" + $Port) $true "managed by current compose stack"
    return
  }

  if (Test-PortAvailable -Port $Port) {
    Add-Check $Checks ("port_" + $ServiceName + "_" + $Port) $false "port is occupied by another process"
    return
  }

  Add-Check $Checks ("port_" + $ServiceName + "_" + $Port) $true "port is free"
}

Add-PortCheck -Checks $checks -RunningServices $runningServices -ServiceName "backend" -Port $backendPort
Add-PortCheck -Checks $checks -RunningServices $runningServices -ServiceName "frontend" -Port $frontendPort
Add-PortCheck -Checks $checks -RunningServices $runningServices -ServiceName "mysql" -Port $mysqlPort
Add-PortCheck -Checks $checks -RunningServices $runningServices -ServiceName "redis" -Port $redisPort

$checks | Format-Table -AutoSize

if (($checks | Where-Object { -not $_.Passed }).Count -gt 0) {
  exit 1
}
