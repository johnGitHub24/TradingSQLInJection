# TradingSQLInJection — 架構

## 一句話

同契約兩條查詢路徑：Vulnerable 字串拼接 vs Secure 參數化，用 H2 本機演示 SQL Injection 成因與修補。

## 分層

```text
Controller  →  Service  →  Repository (JDBC)
   │              │              │
   │              │              ├─ vulnerable: Statement + 字串拼接
   │              │              └─ secure: PreparedStatement + ?
   └─ DTO UserResponse ← domain DemoUser
```

| 套件 | 職責 |
|------|------|
| `vulnerable` | 刻意脆弱實作（教學） |
| `secure` | 修補實作（金樣寫法） |
| `domain`／`dto` | 列模型／API 回應 |
| `config` | OpenAPI、StartupInfoLogger |
| `common` | 全域例外（不外洩堆疊） |

## 為何不用 JPA？

本 Lab 的教學點是 **JDBC Statement vs PreparedStatement**。JPA／Criteria 會隱藏拼接問題，不利對照。

## 資料流

1. `GET .../users?username=X`  
2. Service 委派對應 Repository  
3. Vulnerable：`"... '" + X + "'"` → 可改 WHERE  
4. Secure：`WHERE username = ?` + `setString` → X 只當資料  

## 部署

僅本機。勿 Docker 公開埠、勿接正式 DB。
