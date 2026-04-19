import { existsSync, rmSync } from 'node:fs'
import { basename, relative, resolve } from 'node:path'
import { spawnSync } from 'node:child_process'

const root = resolve(process.cwd())
const target = resolve(root, 'dist')
const relativeTarget = relative(root, target)

if (relativeTarget !== 'dist' || basename(target) !== 'dist') {
  throw new Error(`Refusing to clean unexpected build output path: ${target}`)
}

if (!existsSync(target)) {
  process.exit(0)
}

rmSync(target, { recursive: true, force: true })

if (existsSync(target) && process.platform === 'win32') {
  const cleanup = `
    $root = [System.IO.Path]::GetFullPath($env:CLEAN_DIST_ROOT)
    $target = [System.IO.Path]::GetFullPath($env:CLEAN_DIST_TARGET)
    $expected = [System.IO.Path]::GetFullPath((Join-Path $root 'dist'))
    if ($target -ne $expected) { throw "Refusing to clean unexpected build output path: $target" }
    if (Test-Path -LiteralPath $target) { Remove-Item -LiteralPath $target -Recurse -Force }
  `

  const result = spawnSync(
    'powershell',
    ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', cleanup],
    {
      env: {
        ...process.env,
        CLEAN_DIST_ROOT: root,
        CLEAN_DIST_TARGET: target
      },
      stdio: 'inherit'
    }
  )

  if (result.status !== 0) {
    throw new Error(`PowerShell dist cleanup failed with exit code ${result.status}`)
  }
}

if (existsSync(target)) {
  throw new Error(`Failed to clean build output path: ${target}`)
}
