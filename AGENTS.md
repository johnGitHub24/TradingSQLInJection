# TradingSQLInJection — 專案規則（薄）

繼承：EngineeringOS eos-minimal @ **0.1.29**
公版：`EngineeringOS/eos-minimal/`
權威規格：[TradingSQLInjection-SPEC.md](TradingSQLInjection-SPEC.md)

## EOS 採用模式
- eos-adoption: template
- demo-presentation: off

## 與公版差異

- Backend port: **8100**
- Framework: Spring Boot 3.2 · Java 21 · JDBC
- optional-frontend: **yes**（同埠極簡 static）
- 驗證入口：`.\scripts\check.ps1`
- 本機 Demo：`bootRun` → http://localhost:8100/
- **機密＝`.env`：** `env.example`＋`scripts/init-env.ps1`；`bootRun` 自動 `initEnv`；靶場固定值為 C 級 `LAB-FIXTURE`（EOS `security.md` §機密與 `.env` SOP）
- Vulnerable 套件刻意 SQL 拼接；Secure 必須參數化
- **hover tip（必做 · C5）：** `code-trace.json`＋每鈕 `data-trace`；`presentation=off` 不免除

## 本專案專屬

- Domain: OWASP Security Demo Lab（Vulnerable vs Secure）
- Case：見 `docs/testing.md`（含 TRACE-001）

## 註解深度
- comment_verbosity: **detailed**

## Git Remote
- 帳號：`johnGitHub24`；一專案一 repo

## 回寫
→ `EngineeringOS/eos-minimal/feedback/SYNC_LOG.md`
