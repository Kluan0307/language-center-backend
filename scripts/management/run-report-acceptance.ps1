[CmdletBinding()]
param(
  [switch]$BuildFrontend,
  [switch]$UnitTests,
  [switch]$WithClone
)
$ErrorActionPreference = 'Stop'
$taskRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$taskFrontend = [IO.Path]::GetFullPath((Join-Path $taskRoot '..\..\language-center-web-frontend'))
function Invoke-Checked([string]$Program, [string[]]$Arguments, [string]$LogPath) {
  if ($LogPath) {
    $stepPreference = $ErrorActionPreference
    try {
      $ErrorActionPreference = 'Continue'
      & $Program @Arguments *> $LogPath
      $stepExit = $LASTEXITCODE
    } finally { $ErrorActionPreference = $stepPreference }
    if ($stepExit -ne 0) { Get-Content -LiteralPath $LogPath -Tail 25; throw "Report acceptance stopped; see $LogPath" }
  } else {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Report acceptance stopped: $Program exited with $LASTEXITCODE" }
  }
}
Push-Location -LiteralPath $taskRoot
try {
  New-Item -ItemType Directory -Path (Join-Path $taskRoot 'storage') -Force | Out-Null
  if ($BuildFrontend) {
    $taskOldApi = $env:VITE_API_BASE_URL
    try {
      $env:VITE_API_BASE_URL = '/api/v1'
      Invoke-Checked -Program 'npm' -Arguments @('--prefix', $taskFrontend, 'run', 'build') -LogPath 'storage/bc9-web-build.log'
    } finally { $env:VITE_API_BASE_URL = $taskOldApi }
  }
  if ($UnitTests) {
    Invoke-Checked 'mvn' @('-f', 'academic-service/pom.xml', 'test')
    Invoke-Checked 'mvn' @('-f', 'finance-service/pom.xml', 'test')
    Invoke-Checked -Program 'npm' -Arguments @('--prefix', $taskFrontend, 'test') -LogPath 'storage/bc9-web-tests.log'
  }
  Invoke-Checked 'node' @('scripts/management/verify-bc9-local.cjs')
  Invoke-Checked 'node' @('scripts/management/verify-bc123-ui.cjs')
  Invoke-Checked 'node' @('scripts/management/verify-bc456-ui.cjs')
  Invoke-Checked 'node' @('scripts/management/verify-bc9-ui.cjs')
  Invoke-Checked 'node' @('scripts/management/audit-bc9.cjs')
  if ($WithClone) { Invoke-Checked 'node' @('scripts/management/verify-bc78.cjs') }
  Invoke-Checked 'node' @('scripts/management/report-bc9.cjs')
} finally { Pop-Location }
