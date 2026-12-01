# SCAN 階段（預留 · 不進 Pure check）

對齊 EOS `knowledge/security.md`：**禁止**把 ZAP／Sonar／Dependency-Check／Semgrep 併入 `scripts/check.ps1`。

## 建議本機指令（手動）

| 工具 | 用途 | 範例 |
|------|------|------|
| Semgrep | SAST 規則（SQL 拼接等） | `semgrep --config=p/owasp-top-ten src/` |
| OWASP ZAP | DAST（bootRun UP 後） | 對 `http://localhost:8100/api/vulnerable/` 掃 |
| Dependency-Check | SCA | `dependency-check -s .` |
| SonarQube | 可選 SAST | 專案若宣告 `optional-sonar: yes` |

## 本倉腳本

- `.\docs\scan\run-scan-hints.ps1` — 只印建議指令，不要求工具已安裝  

證據掛 Review／Release 可選欄，**不**取代 `check` 或 Runtime Smoke。
