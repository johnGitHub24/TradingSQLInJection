# TradingSQLInJection — 測試設計

## 驗證入口

```powershell
.\scripts\check.ps1
.\docs\scan\run-scan-hints.ps1
# bootRun UP (:8100) 後：
.\docs\run-release-gate.ps1 -SkipCheck
```

## Case 一覽

| Case | 主題 | Vulnerable / Secure 斷言 |
|------|------|--------------------------|
| SQLI-001～003 | SQL Injection | 正常皆 1 筆；注入 Vulnerable＝3、Secure＝0 |
| XSS-001／002 | XSS | Vulnerable 含原樣 `<script>`；Secure 為 `&lt;script&gt;` |
| CSRF-001／002 | CSRF | 無 Token 可轉；Secure 無 Token＝403、有 Token＝OK |
| IDOR-001／002 | BOLA | Vulnerable 可讀 102；Secure alice 讀 102＝404、101＝OK |
| AUTH-001／002 | Broken Auth | 弱密碼僅 Vulnerable；Secure 拒 `password` |
| BAC-001／002 | Access Control | Vulnerable 開放 secrets；Secure 需 `X-Demo-Role: ADMIN` |
| SSRF-001／002 | SSRF | Secure 允許 `/api/demo/ssrf-target` 的本機靶 `/ok`；拒 `example.com` |
| PATH-001／002 | Path Traversal | Vulnerable 讀 `../secret-outside.txt`；Secure jail 拒絕 |
| CMD-001／002 | Command Injection | Vulnerable output 含 PWNED；Secure 白名單拒 |
| SDE-001／002 | Sensitive Data | Vulnerable 明文密碼；Secure `***` |

詳述與 Demo 步驟見 [案例說明.html](案例說明.html)（[md](案例說明.md)）。

## Runtime Smoke

| 腳本 | 訊號 |
|------|------|
| run-l0-smoke.ps1 | ALL_L0_SMOKE_OK |
| run-api-smoke.ps1 | ALL_API_SMOKE_OK |
| run-ui-smoke.ps1 | ALL_UI_SMOKE_OK（含 glossary／案例頁） |
| run-release-gate.ps1 | ALL_RELEASE_GATE_OK |

## Performance

N/A
