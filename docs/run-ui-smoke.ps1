# run-ui-smoke.ps1 - 輕量 UI Smoke（教學入口＋案例卡＋SQLI 區）
param(
    [string]$BaseUrl = 'http://localhost:8100'
)

. "$PSScriptRoot\smoke-utf8.ps1"
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

Write-Host "UI Smoke -> $BaseUrl" -ForegroundColor Cyan

$html = Get-SmokeWebText -Url $BaseUrl -TimeoutSec 5
# 鈕的 data-testid（btn-vuln 等）由 JS mount 動態掛上；靜態頁驗腳本標記＋掛載點即可
$required = @(
    'TradingSQLInJection',
    'data-testid="nav-glossary"',
    'data-testid="nav-manual"',
    'data-testid="nav-cases"',
    'data-eos-demo-entry="true"',
    'data-testid="sqli-try"',
    'data-testid="card-sqli"',
    'data-testid="card-scope"',
    'data-testid="trace-hint"',
    "vulnTestId: 'btn-vuln'",
    "secureTestId: 'btn-secure'",
    'data-trace',
    '/code-trace.json',
    'sqli-trace.js',
    '/api/vulnerable/users',
    '/api/secure/users'
)
foreach ($token in $required) {
    if ($html -notmatch [regex]::Escape($token)) {
        throw "UI Smoke missing marker: $token"
    }
}

$trace = Get-SmokeWebText -Url "$BaseUrl/code-trace.json" -TimeoutSec 5
if ($trace -notmatch 'action:sqli-vuln' -or $trace -notmatch 'action:scope-secure' -or $trace -notmatch '"entries"' -or $trace -notmatch '"methods"') {
    throw 'code-trace.json missing action/entries/methods'
}
Write-Host 'code-trace=OK' -ForegroundColor Green

$glossary = Get-SmokeWebText -Url "$BaseUrl/docs/glossary.html" -TimeoutSec 5
if ($glossary -notmatch 'SQL Injection' -or $glossary -notmatch 'PreparedStatement') {
    throw 'glossary missing core terms'
}
Write-Host 'glossary=OK' -ForegroundColor Green

$casesHtml = Get-SmokeWebText -Url "$BaseUrl/docs/案例說明.html" -TimeoutSec 5
if ($casesHtml -notmatch '案例說明') {
    throw 'cases page shell missing'
}
$casesMd = Get-SmokeWebText -Url "$BaseUrl/docs/案例說明.md" -TimeoutSec 5
if ($casesMd -notmatch 'CWE-89' -and $casesMd -notmatch 'SQL Injection' -and $casesMd -notmatch 'SQLI') {
    throw 'cases markdown missing SQLI section'
}
Write-Host 'cases=OK' -ForegroundColor Green

Write-Host 'home-markers=OK' -ForegroundColor Green
Write-Host 'ALL_UI_SMOKE_OK' -ForegroundColor Green
