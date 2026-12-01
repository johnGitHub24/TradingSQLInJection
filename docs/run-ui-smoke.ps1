# run-ui-smoke.ps1 - 輕量 UI Smoke（教學入口＋案例卡＋SQLI 區）
param(
    [string]$BaseUrl = 'http://localhost:8100'
)

. "$PSScriptRoot\smoke-utf8.ps1"
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

Write-Host "UI Smoke -> $BaseUrl" -ForegroundColor Cyan

$html = Get-SmokeWebText -Url $BaseUrl -TimeoutSec 5
$required = @(
    'TradingSQLInJection',
    'data-testid="nav-glossary"',
    'data-testid="nav-manual"',
    'data-testid="nav-cases"',
    'data-eos-demo-entry="true"',
    'data-testid="btn-vuln"',
    'data-testid="btn-secure"',
    'data-testid="card-sqli"',
    '/api/vulnerable/users',
    '/api/secure/users'
)
foreach ($token in $required) {
    if ($html -notmatch [regex]::Escape($token)) {
        throw "UI Smoke missing marker: $token"
    }
}

$glossary = Get-SmokeWebText -Url "$BaseUrl/docs/glossary.html" -TimeoutSec 5
if ($glossary -notmatch 'SQL Injection' -or $glossary -notmatch 'PreparedStatement') {
    throw 'glossary missing core terms'
}
Write-Host 'glossary=OK' -ForegroundColor Green

$cases = Get-SmokeWebText -Url "$BaseUrl/docs/案例說明.html" -TimeoutSec 5
if ($cases -notmatch 'CWE-89' -and $cases -notmatch 'SQL Injection') {
    throw 'cases page missing SQLI section'
}
Write-Host 'cases=OK' -ForegroundColor Green

Write-Host 'home-markers=OK' -ForegroundColor Green
Write-Host 'ALL_UI_SMOKE_OK' -ForegroundColor Green
