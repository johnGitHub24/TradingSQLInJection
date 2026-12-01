# run-l0-smoke.ps1 - L0 probe (health + UI; 教學展示層依 eos-demo.profile.json)
param(
    [string]$BaseUrl = 'http://localhost:8100'
)

. "$PSScriptRoot\smoke-utf8.ps1"
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$healthUrl = '{0}/actuator/health' -f $BaseUrl

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$eosHooks = Join-Path (Split-Path $projectRoot -Parent) 'EngineeringOS\eos-minimal\hooks'
if (-not (Test-Path -LiteralPath $eosHooks)) {
    $eosHooks = Join-Path (Split-Path (Split-Path $projectRoot -Parent) -Parent) 'EngineeringOS\eos-minimal\hooks'
}

$demoPresentationOn = $false
$profileScript = Join-Path $eosHooks 'Get-EosDemoProfile.ps1'
if (Test-Path -LiteralPath $profileScript) {
    . $profileScript
    $eosProfile = Get-EosDemoProfile -ProjectRoot $projectRoot
    $demoPresentationOn = Test-EosDemoPresentationEnabled -Profile $eosProfile
}

function Write-L0Skip {
    param([string]$Name)
    Write-Host "SKIP $Name (demoPresentation=off)" -ForegroundColor DarkYellow
}

Write-Host "L0 Smoke -> $BaseUrl (presentationLayer=$demoPresentationOn)" -ForegroundColor Cyan

$h = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 5
if ($h.status -ne 'UP') { throw "health not UP: $($h.status)" }
Write-Host 'health=UP' -ForegroundColor Green

$homeHtml = Get-SmokeWebText -Url $BaseUrl -TimeoutSec 5
if ($homeHtml -notmatch 'TradingSQLInJection') {
    throw 'UI home missing TradingSQLInJection title'
}
Write-Host 'UI=200' -ForegroundColor Green

if ($demoPresentationOn) {
    if (-not (Test-EosDemoEntry -Html $homeHtml)) {
        throw 'UI home missing data-eos-demo-entry — presentation on requires Demo entry'
    }
    Write-Host 'demo-entry=OK' -ForegroundColor Green
}
else {
    Write-L0Skip 'demo-entry'
    Write-L0Skip 'svp-header'
    Write-L0Skip 'service-links.manifest'
    Write-L0Skip 'blueprint'
    Write-L0Skip 'javadoc'
    Write-L0Skip 'test-reports'
}

Write-Host ''
Write-Host 'ALL_L0_SMOKE_OK' -ForegroundColor Green
