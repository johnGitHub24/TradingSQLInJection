# TradingSQLInJection — 專案規則（薄）

繼承：EngineeringOS eos-minimal @ **0.1.29**
公版：`EngineeringOS/eos-minimal/`
權威規格：[TradingSQLInjection-SPEC.md](TradingSQLInjection-SPEC.md)

## EOS 採用模式
- eos-adoption: template
- demo-presentation: off # docs/eos-demo.profile.json

## 與公版差異

- Backend port: **8100**（8099 衝突時改此埠）
- Framework: Spring Boot 3.2 · Java 21 · JDBC
- DB: H2 in-memory（users／orders／balances）
- optional-frontend: **yes**（同埠極簡 static；presentation=off）
- 驗證入口：`.\scripts\check.ps1`
- 本機 Demo：IntelliJ／Gradle `bootRun`（**勿**對 `*Application` 綠箭頭）→ http://localhost:8100/
- IntelliJ：`.\scripts\fix-intellij-run.ps1` → Run 選 **TradingSqlInjectionApplication**／**bootRun (Gradle)**；見 [`docs/IntelliJ-IDE-啟動設定.md`](docs/IntelliJ-IDE-啟動設定.md)
- **Runtime Smoke：** `.\docs\run-release-gate.ps1`；SCAN：`.\docs\scan\run-scan-hints.ps1`（不進 check）
- **教學（必做）：** 名詞小辭典／使用介紹／案例說明（五階段）／截圖操作手冊 `.\docs\run-manual.ps1` → `/manual/`
- **hover 呼叫鏈（必做 · EOS C5／機制 4，不可選）：** 每張議題卡 Vulnerable／Secure 鈕 `data-trace`＋`static/code-trace.json`＋`sqli-trace.js`；tip＝HTTP 入口→Controller→Service 中文；金樣對照 `TradingProtection`
- Docs standard：`knowledge/documentation.md`
- **機密＝`.env`：** `env.example`（進 git）＋`scripts/init-env.ps1`；`bootRun` 依賴 `initEnv`；本倉**無 A 級機密**（H2 sa／空密碼可由 `DB_*` 覆寫）；靶場 `password_plain`／`TOP-SECRET-DEMO` 為 **C 級 `LAB-FIXTURE`**（刻意弱點、虛構值，不走 `.env`，禁止公開部署）（EOS `security.md` §機密與 `.env` SOP）

- 無 Spring Security 模組 → Demo 標頭模擬身分／角色／CSRF
- **刻意例外：** `vulnerable` 教學弱點；`secure` 必須修補
- `presentationLayer: off` **不免除** hover tip（畫面已有多入口 API 鈕）

## 本專案專屬

- Domain: OWASP（Open Worldwide Application Security Project／開放全球應用程式安全專案）Security Demo Lab（SQLI／XSS／CSRF／IDOR／Auth／BAC／SSRF／Path／Cmd／SDE）
- Case：見 `docs/testing.md`（含 TRACE-001）
- 架構：`docs/architecture.md`；DB：`docs/資料庫設計.md`；測試：`docs/testing.md`
- API：[API規格書.md](API規格書.md)
- **禁止**公開部署 Vulnerable API

## 註解深度
- comment_verbosity: **detailed**
- 權威：`EngineeringOS/eos-minimal/knowledge/comments.md` §0／§3b

## Git Remote
- 帳號：`johnGitHub24`；一專案一 repo

## 回寫
→ `EngineeringOS/eos-minimal/feedback/SYNC_LOG.md`
