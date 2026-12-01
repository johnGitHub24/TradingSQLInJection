# run-release-gate.ps1 - Release gate: check + L1 Smoke
param(
    [string]$BaseUrl = 'http://localhost:8100',
    [switch]$SkipCheck,
    [switch]$SkipSmoke,
    [switch]$SkipUi,
    [switch]$InstallUiDeps
)

. "$PSScriptRoot\smoke-utf8.ps1"
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$here = $PSScriptRoot

Write-Host '=== Release Gate (check + L1 Smoke) ===' -ForegroundColor Yellow
Write-Host 'Graph: docs/graph-routing.md' -ForegroundColor DarkGray

if (-not $SkipCheck) {
    Write-Host ''
    Write-Host '[1/2] Pure check (scripts/check.ps1)...' -ForegroundColor Cyan
    & (Join-Path $projectRoot 'scripts\check.ps1')
    $checkExit = $LASTEXITCODE
    if ($checkExit -and $checkExit -ne 0) { exit $checkExit }
    Write-Host '[OK] check passed' -ForegroundColor Green
} else {
    Write-Host '[1/2] SkipCheck — assuming check already green' -ForegroundColor DarkYellow
}

if ($SkipSmoke) {
    Write-Host ''
    Write-Host '[2/2] SkipSmoke — ends at check (NOT for delivery)' -ForegroundColor DarkYellow
    Write-Host 'ALL_RELEASE_GATE_CHECK_OK' -ForegroundColor Green
    exit 0
}

Write-Host ''
Write-Host '[2/2] L1 Smoke (bootRun must be UP)...' -ForegroundColor Cyan
$healthUrl = '{0}/actuator/health' -f $BaseUrl.TrimEnd('/')
try {
    $h = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 5
    if ($h.status -ne 'UP') { throw "health=$($h.status)" }
} catch {
    Write-Host "Service not ready: $healthUrl" -ForegroundColor Red
    Write-Host 'Start bootRun in another terminal, then re-run.' -ForegroundColor Yellow
    exit 1
}

$smokeArgs = @{ BaseUrl = $BaseUrl }
if ($SkipUi) { $smokeArgs['SkipUi'] = $true }
if ($InstallUiDeps) { $smokeArgs['InstallUiDeps'] = $true }
& (Join-Path $here 'run-smoke-l1.ps1') @smokeArgs
$smokeExit = $LASTEXITCODE
if ($smokeExit -and $smokeExit -ne 0) { exit $smokeExit }

Write-Host ''
Write-Host 'ALL_RELEASE_GATE_OK' -ForegroundColor Green
