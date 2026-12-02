# run-api-smoke.ps1 - L1 API Runtime Smoke (TradingSQLInJection OWASP Lab)
param(
    [string]$BaseUrl = 'http://localhost:8100'
)

. "$PSScriptRoot\smoke-utf8.ps1"
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$healthUrl = '{0}/actuator/health' -f $BaseUrl
# 明確 percent-encode，避免 PS／HTTP 對單引號處理歧義
$sqliInjectEnc = 'admin%27%20OR%20%271%27%3D%271'
$results = @{}

function Pass([string]$id, [string]$detail) {
    $script:results[$id] = $detail
    Write-Host "$id PASS" -ForegroundColor Green
}

function Get-JsonList {
    param([Parameter(Mandatory)][string]$Uri, [hashtable]$Headers = $null)
    $params = @{ Uri = $Uri; UseBasicParsing = $true; TimeoutSec = 10 }
    if ($Headers) { $params['Headers'] = $Headers }
    $raw = (Invoke-WebRequest @params).Content
    if ([string]::IsNullOrWhiteSpace($raw)) { return @() }
    $parsed = $raw | ConvertFrom-Json
    if ($null -eq $parsed) { return @() }
    if ($parsed -is [System.Array]) { return $parsed }
    return @($parsed)
}

function Get-JsonCount {
    param($Items)
    if ($null -eq $Items) { return 0 }
    if ($Items -is [System.Array]) { return $Items.Length }
    return 1
}

Write-Host "API Smoke L1 -> $BaseUrl" -ForegroundColor Cyan
$h = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 5
if ($h.status -ne 'UP') { throw "health not UP: $($h.status)" }
Write-Host 'health=UP' -ForegroundColor Green
$ui = Invoke-WebRequest -Uri $BaseUrl -UseBasicParsing -TimeoutSec 5
if ($ui.StatusCode -ne 200) { throw "UI home not 200" }
Write-Host 'UI=200' -ForegroundColor Green

# SQLI
$vulnOk = Get-JsonList -Uri "$BaseUrl/api/vulnerable/users?username=admin"
$secureOk = Get-JsonList -Uri "$BaseUrl/api/secure/users?username=admin"
if ((Get-JsonCount $vulnOk) -ne 1 -or (Get-JsonCount $secureOk) -ne 1) { throw 'SQLI-001 failed' }
Pass 'SQLI-001' 'admin=1'
$vulnInject = Get-JsonList -Uri "$BaseUrl/api/vulnerable/users?username=$sqliInjectEnc"
if ((Get-JsonCount $vulnInject) -ne 3) { throw "SQLI-002 count=$(Get-JsonCount $vulnInject)" }
Pass 'SQLI-002' 'vuln=3'
$secureInject = Get-JsonList -Uri "$BaseUrl/api/secure/users?username=$sqliInjectEnc"
if ((Get-JsonCount $secureInject) -ne 0) { throw "SQLI-003 count=$(Get-JsonCount $secureInject)" }
Pass 'SQLI-003' 'secure=0'

# XSS
$xssPayload = [uri]::EscapeDataString('<script>alert(1)</script>')
$xv = (Invoke-WebRequest -Uri "$BaseUrl/api/vulnerable/xss?q=$xssPayload" -UseBasicParsing).Content
$xs = (Invoke-WebRequest -Uri "$BaseUrl/api/secure/xss?q=$xssPayload" -UseBasicParsing).Content
if ($xv -notmatch '<script>alert\(1\)</script>') { throw 'XSS-001' }
if ($xs -notmatch '&lt;script&gt;' -or $xs -match '<script>alert\(1\)</script>') { throw 'XSS-002' }
Pass 'XSS-001' 'reflected'
Pass 'XSS-002' 'escaped'

# CSRF
$csrfBody = '{"to":"bob","amount":1}'
$vt = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/vulnerable/transfer" -Headers @{ 'X-Demo-User' = 'alice' } -ContentType 'application/json' -Body $csrfBody
if ($vt.csrfProtected -ne $false) { throw 'CSRF-001' }
Pass 'CSRF-001' 'no-token-ok'
try {
    Invoke-WebRequest -Method Post -Uri "$BaseUrl/api/secure/transfer" -Headers @{ 'X-Demo-User' = 'alice' } -ContentType 'application/json' -Body $csrfBody -UseBasicParsing | Out-Null
    throw 'CSRF-002 expected 403'
} catch {
    if ($_.Exception.Message -eq 'CSRF-002 expected 403') { throw }
    $code = [int]$_.Exception.Response.StatusCode
    if ($code -ne 403) { throw "CSRF-002 got $code" }
}
$token = (Invoke-RestMethod -Uri "$BaseUrl/api/secure/csrf-token" -Headers @{ 'X-Demo-User' = 'alice' }).csrfToken
$st = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/secure/transfer" -Headers @{ 'X-Demo-User' = 'alice'; 'X-CSRF-TOKEN' = $token } -ContentType 'application/json' -Body $csrfBody
if ($st.csrfProtected -ne $true) { throw 'CSRF-002 token path' }
Pass 'CSRF-002' 'token-required'

# IDOR
$idorV = Invoke-RestMethod -Uri "$BaseUrl/api/vulnerable/orders/102"
if ($idorV.ownerUsername -ne 'bob') { throw 'IDOR-001' }
Pass 'IDOR-001' 'cross-read'
try {
    Invoke-WebRequest -Uri "$BaseUrl/api/secure/orders/102" -Headers @{ 'X-Demo-User' = 'alice' } -UseBasicParsing | Out-Null
    throw 'IDOR-002 expected 404'
} catch {
    if ($_.Exception.Message -eq 'IDOR-002 expected 404') { throw }
    if ([int]$_.Exception.Response.StatusCode -ne 404) { throw 'IDOR-002' }
}
Pass 'IDOR-002' 'owner-check'

# SCOPE（角色 × 跨組別範圍控制：Policy + Interceptor）
$leadHeaders = @{ 'X-Requested-With' = 'XMLHttpRequest'; 'X-Demo-User' = 'north_lead'; 'X-Demo-Role' = 'ROLE_TEAM_LEAD'; 'X-Demo-Org' = 'NORTH' }
$adminHeaders = @{ 'X-Requested-With' = 'XMLHttpRequest'; 'X-Demo-User' = 'sys_admin'; 'X-Demo-Role' = 'ROLE_ADMIN'; 'X-Demo-Org' = 'HQ' }
$scopeList = Invoke-RestMethod -Uri "$BaseUrl/api/secure/scoped-accounts?role=ROLE_MEMBER" -Headers $leadHeaders
if ($scopeList.count -ne 1) { throw "SCOPE list filter expected 1 got $($scopeList.count)" }
$scopeOk = Invoke-RestMethod -Uri "$BaseUrl/api/secure/scoped-accounts/204" -Headers $leadHeaders
if ($scopeOk.username -ne 'north_trader') { throw 'SCOPE control group 204 failed' }
Pass 'SCOPE-003-OK' 'control-204+list-filter'
foreach ($case in @(
    @{ Id = 'SCOPE-003-CROSS'; Method = 'Get';  Uri = "$BaseUrl/api/secure/scoped-accounts/206"; Headers = $leadHeaders; Body = $null },
    @{ Id = 'SCOPE-003-HIGH';  Method = 'Get';  Uri = "$BaseUrl/api/secure/scoped-accounts/207"; Headers = $leadHeaders; Body = $null },
    @{ Id = 'SCOPE-004-ROLE';  Method = 'Post'; Uri = "$BaseUrl/api/secure/scoped-accounts/assign-role"; Headers = $leadHeaders; Body = 'accountId=999999999&role=ROLE_ADMIN' },
    @{ Id = 'SCOPE-005-ORG';   Method = 'Post'; Uri = "$BaseUrl/api/secure/scoped-accounts/update"; Headers = $leadHeaders; Body = 'account.id=999999999&account.org.id=30' },
    @{ Id = 'SCOPE-006-NEST';  Method = 'Post'; Uri = "$BaseUrl/api/secure/scoped-accounts/update"; Headers = $adminHeaders; Body = 'account.id=999999999&_account.org.isDel=true' },
    @{ Id = 'SCOPE-007-MIS';   Method = 'Post'; Uri = "$BaseUrl/api/secure/scoped-accounts/assign-role"; Headers = $leadHeaders; Body = 'accountId=204&roleLinkId=306&role=ROLE_MEMBER' }
)) {
    try {
        $p = @{ Method = $case.Method; Uri = $case.Uri; Headers = $case.Headers; UseBasicParsing = $true }
        if ($case.Body) { $p['ContentType'] = 'application/x-www-form-urlencoded'; $p['Body'] = $case.Body }
        Invoke-WebRequest @p | Out-Null
        throw "$($case.Id) expected 403"
    } catch {
        if ($_.Exception.Message -eq "$($case.Id) expected 403") { throw }
        if ([int]$_.Exception.Response.StatusCode -ne 403) { throw "$($case.Id) got $([int]$_.Exception.Response.StatusCode)" }
    }
    Pass $case.Id '403-denied'
}

# AUTH
$loginV = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/vulnerable/login" -ContentType 'application/json' -Body '{"username":"alice","password":"password"}'
if ($loginV.token -ne 'token-alice') { throw 'AUTH-001' }
Pass 'AUTH-001' 'weak-password'
try {
    Invoke-WebRequest -Method Post -Uri "$BaseUrl/api/secure/login" -ContentType 'application/json' -Body '{"username":"alice","password":"password"}' -UseBasicParsing | Out-Null
    throw 'AUTH-002 expected 401'
} catch {
    if ($_.Exception.Message -eq 'AUTH-002 expected 401') { throw }
    if ([int]$_.Exception.Response.StatusCode -ne 401) { throw 'AUTH-002' }
}
Pass 'AUTH-002' 'reject-weak'

# BAC
$null = Invoke-RestMethod -Uri "$BaseUrl/api/vulnerable/admin/secrets"
Pass 'BAC-001' 'open-admin'
try {
    Invoke-WebRequest -Uri "$BaseUrl/api/secure/admin/secrets" -Headers @{ 'X-Demo-Role' = 'USER' } -UseBasicParsing | Out-Null
    throw 'BAC-002 expected 403'
} catch {
    if ($_.Exception.Message -eq 'BAC-002 expected 403') { throw }
    if ([int]$_.Exception.Response.StatusCode -ne 403) { throw 'BAC-002' }
}
Pass 'BAC-002' 'admin-only'

# SSRF（動態本機靶 /api/demo/ssrf-target；禁止自打應用埠）
$ssrfTarget = (Invoke-RestMethod -Uri "$BaseUrl/api/demo/ssrf-target" -TimeoutSec 5).url
try {
    Invoke-WebRequest -Uri "$BaseUrl/api/secure/fetch?url=$([uri]::EscapeDataString('http://example.com/'))" -UseBasicParsing -TimeoutSec 5 | Out-Null
    throw 'SSRF-002 expected 400'
} catch {
    if ($_.Exception.Message -eq 'SSRF-002 expected 400') { throw }
    if ($null -eq $_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 400) { throw 'SSRF-002' }
}
$ssrfOk = Invoke-RestMethod -Uri "$BaseUrl/api/secure/fetch?url=$([uri]::EscapeDataString($ssrfTarget))" -TimeoutSec 5
if ($ssrfOk.status -ne 200) { throw 'SSRF-001' }
Pass 'SSRF-001' 'allow-target'
Pass 'SSRF-002' 'deny-external'

# PATH
$pathV = Invoke-RestMethod -Uri "$BaseUrl/api/vulnerable/files?name=$([uri]::EscapeDataString('../secret-outside.txt'))"
if ($pathV.content -ne 'TOP-SECRET-DEMO') { throw 'PATH-001' }
Pass 'PATH-001' 'traverse'
try {
    Invoke-WebRequest -Uri "$BaseUrl/api/secure/files?name=$([uri]::EscapeDataString('../secret-outside.txt'))" -UseBasicParsing | Out-Null
    throw 'PATH-002 expected 400'
} catch {
    if ($_.Exception.Message -eq 'PATH-002 expected 400') { throw }
    if ([int]$_.Exception.Response.StatusCode -ne 400) { throw 'PATH-002' }
}
Pass 'PATH-002' 'jail'

# CMD
$cmdV = Invoke-RestMethod -Uri "$BaseUrl/api/vulnerable/echo?text=$([uri]::EscapeDataString('hi & echo PWNED'))"
if ("$($cmdV.output)" -notmatch 'PWNED') { throw 'CMD-001' }
Pass 'CMD-001' 'injected'
try {
    Invoke-WebRequest -Uri "$BaseUrl/api/secure/echo?text=$([uri]::EscapeDataString('hi & echo PWNED'))" -UseBasicParsing | Out-Null
    throw 'CMD-002 expected 400'
} catch {
    if ($_.Exception.Message -eq 'CMD-002 expected 400') { throw }
    if ([int]$_.Exception.Response.StatusCode -ne 400) { throw 'CMD-002' }
}
Pass 'CMD-002' 'whitelist'

# SDE
$sdeV = Invoke-RestMethod -Uri "$BaseUrl/api/vulnerable/profile?username=admin"
$sdeS = Invoke-RestMethod -Uri "$BaseUrl/api/secure/profile?username=admin"
if ($sdeV.password -ne 'admin123') { throw 'SDE-001' }
if ($sdeS.password -ne '***') { throw 'SDE-002' }
Pass 'SDE-001' 'plaintext'
Pass 'SDE-002' 'masked'

Write-Host ''
Write-Host 'ALL_API_SMOKE_OK' -ForegroundColor Green
Write-Host ('cases: ' + (($results.GetEnumerator() | ForEach-Object { '{0}={1}' -f $_.Key, $_.Value }) -join ' ; '))
