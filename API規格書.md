# TradingSQLInJection — API 規格書

Base：`http://localhost:8100`  
OpenAPI：`/v3/api-docs` · Swagger UI：`/swagger-ui.html`

## GET `/api/vulnerable/users`

| 項目 | 值 |
|------|-----|
| Query | `username`（必填） |
| 成功 | `200` + `UserResponse[]` |
| 實作 | 字串拼接 SQL（**可注入**） |

範例回應（正常）：

```json
[{ "id": 1, "username": "admin", "email": "admin@example.local", "role": "ADMIN" }]
```

注入 `username=admin' OR '1'='1` → 回傳種子全部列（3 筆）。

## GET `/api/secure/users`

| 項目 | 值 |
|------|-----|
| Query | `username`（必填） |
| 成功 | `200` + `UserResponse[]` |
| 實作 | `PreparedStatement` 參數化 |

同注入字串 → `[]`（無符合字面 username 的列）。

## UserResponse

| 欄位 | 型別 |
|------|------|
| id | number |
| username | string |
| email | string |
| role | string |

## 其他

| 路徑 | 說明 |
|------|------|
| `GET /actuator/health` | 健康檢查 |
| `GET /` | Demo 對照頁 |
| `/h2-console` | H2（JDBC URL 見啟動橫幅） |
