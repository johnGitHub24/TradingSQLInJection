# run-scan-hints.ps1 — SCAN 階段提示（不執行外部掃描器；不進 check）
$ErrorActionPreference = 'Stop'
Write-Host '=== SCAN hints (manual; not part of check.ps1) ===' -ForegroundColor Cyan
Write-Host '1) Semgrep:  semgrep --config=p/owasp-top-ten src/'
Write-Host '2) ZAP DAST: bootRun UP then scan http://localhost:8100/api/vulnerable/'
Write-Host '3) Dependency-Check / Sonar: optional; never merge into scripts/check.ps1'
Write-Host 'SCAN_HINTS_OK' -ForegroundColor Green
