# TradingSQLInJection — OWASP Security Demo Lab

**OWASP**＝**Open Worldwide Application Security Project**（開放全球應用程式安全專案；舊稱 *Open Web Application Security Project*／開放網頁應用程式安全專案）。

Spring Boot + H2 · **十議題 Vulnerable vs Secure** · 埠 **8100**  
繼承 EngineeringOS eos-minimal @ **0.1.29**。

> **警告：** 刻意保留漏洞版本，只在本機隔離環境執行，使用虛構資料，**不要部署到公開網路**。

## 文件入口（教學）

| 文件 | 說明 |
|------|------|
| [docs/名詞小辭典.md](docs/名詞小辭典.md) · [/docs/glossary.html](http://localhost:8100/docs/glossary.html) | 名詞詞彙白話 |
| [docs/使用介紹.md](docs/使用介紹.md) · [/docs/使用介紹.html](http://localhost:8100/docs/使用介紹.html) | 上手與學習順序 |
| [docs/案例說明.md](docs/案例說明.md) · [/docs/案例說明.html](http://localhost:8100/docs/案例說明.html) | **每案五階段**說明 |
| [docs/manual/](docs/manual/) · [/manual/操作手冊.html](http://localhost:8100/manual/操作手冊.html) | **截圖操作手冊**（`run-manual.ps1`） |
| [TradingSQLInjection-SPEC.md](TradingSQLInjection-SPEC.md) | 權威規格 |
| [docs/architecture.md](docs/architecture.md) | 架構 |
| [docs/testing.md](docs/testing.md) | Case／Smoke |
| [docs/資料庫設計.md](docs/資料庫設計.md) | H2 schema |
| [API規格書.md](API規格書.md) | API 契約 |
| [docs/scan/](docs/scan/) | SCAN 提示（不進 check） |

## 快速開始

```powershell
.\scripts\check.ps1
.\gradlew.bat bootRun
# 另開終端（UP 後）：
.\docs\run-release-gate.ps1 -SkipCheck
.\docs\run-manual.ps1          # 產截圖手冊；再重啟 bootRun 才有 /manual/
# 瀏覽 http://localhost:8100/
```

## 十議題

SQL Injection · XSS · CSRF · IDOR／BOLA · Broken Auth · Broken Access Control · SSRF · Path Traversal · Command Injection · Sensitive Data Exposure  

每案說明見 **案例說明**；詞彙見 **名詞小辭典**。
