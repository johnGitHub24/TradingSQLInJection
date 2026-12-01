# TradingSQLInJection — 規格書（SPEC）

> **OWASP**＝Open Worldwide Application Security Project（開放全球應用程式安全專案；舊稱 Open Web Application Security Project）Security Demo Lab · 第一里程碑：SQL Injection  

> 繼承 EngineeringOS eos-minimal @ 0.1.29

## 1. 目標

建立可執行的 Spring Boot + H2 Demo，讓工程師完整走完五階段：

1. **VULNERABLE CODE** — 字串拼接 SQL  
2. **SCAN** —（本里程碑文件預留；工具下一里程碑）  
3. **ANALYSIS** — 成因／條件／影響  
4. **REMEDIATION** — PreparedStatement 修補  
5. **SECURITY TEST** — 成對測試證明修補有效  

## 2. 範圍（里程碑 1）

| 做 | 不做（之後） |
|----|--------------|
| Vulnerable／Secure 兩條 API | XSS／CSRF／SSRF 等其他議題 |
| H2 虛構 users | 公開網路部署 |
| 單元＋整合 Case SQLI-001～003 | ZAP／Sonar 併入 `check.ps1` |
| 同埠簡易 Demo 頁 | Demo-ready 滿版 SVP／操作手冊 |

## 3. API 契約

| 方法 | 路徑 | 說明 |
|------|------|------|
| GET | `/api/vulnerable/users?username=` | 字串拼接（可注入） |
| GET | `/api/secure/users?username=` | PreparedStatement（不可注入） |

種子使用者：`admin`／`alice`／`bob`（虛構）。

經典 payload：`admin' OR '1'='1`  
→ Vulnerable 回 3 筆；Secure 回 `[]`。

## 4. 技術

- Java 21 · Spring Boot 3.2 · JDBC（非 JPA，刻意示範 Statement）  
- H2 in-memory · 埠 **8100**  
- 驗證：`.\scripts\check.ps1`（unit + integration）  
- 啟動：Gradle `bootRun`（勿綠箭頭）  

## 5. 安全邊界（強制）

- Vulnerable 路徑僅本機隔離練習。  
- 禁止提交真實帳密／連正式庫。  
- 刻意違反公版 `EOS-SEC-QUERY` **僅限** `com.trading.sqli.vulnerable` 套件；`secure` 必須參數化。  

## 6. Acceptance

- [ ] `.\scripts\check.ps1` 綠  
- [ ] SQLI-001／002／003 單元＋整合成對  
- [ ] `bootRun` 後首頁可對照兩條 API  
- [ ] README 說明五階段與本機警告  
