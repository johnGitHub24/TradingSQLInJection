# run-smoke-l1.ps1 - L1 orchestrator: L0 + API + UI
param(
    [string]$BaseUrl = 'http://localhost:8100',
    [switch]$SkipUi,
    [switch]$InstallUiDeps
)

. "$PSScriptRoot\smoke-utf8.ps1"
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot

Write-Host '=== L1 Smoke (L0 + API + UI) ===' -ForegroundColor Yellow

& (Join-Path $here 'run-l0-smoke.ps1') -BaseUrl $BaseUrl
$l0Exit = $LASTEXITCODE
if ($l0Exit -and $l0Exit -ne 0) { exit $l0Exit }

& (Join-Path $here 'run-api-smoke.ps1') -BaseUrl $BaseUrl
$apiExit = $LASTEXITCODE
if ($apiExit -and $apiExit -ne 0) { exit $apiExit }

$uiAuto = 'N/A'
if (-not $SkipUi) {
    & (Join-Path $here 'run-ui-smoke.ps1') -BaseUrl $BaseUrl
    $uiExit = $LASTEXITCODE
    if ($uiExit -and $uiExit -ne 0) {
        Write-Host 'UI automation=FAIL' -ForegroundColor Red
        exit $uiExit
    }
    $uiAuto = 'PASS'
}

Write-Host ''
Write-Host '=== L1 Smoke complete ===' -ForegroundColor Green
Write-Host "UI automation=$uiAuto"
