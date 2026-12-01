# Graph 路由（最小落地）

> **權威規則：** EngineeringOS `knowledge/agent-engineering.md` §3  
> **本檔定位：** 本專案節點／邊／狀態；**非**第二套規則。

## 一句話

- **單 Agent：** 完工報告 `EOS-GRAPH`＝**N/A** 即合規。  
- **本倉：** 單服務 SQL Injection Lab → `EOS-GRAPH=N/A`。

## 兩入口 + 一編排（Pure 不破）

```text
scripts/check.ps1  →  gradlew check
docs/run-release-gate.ps1  →  check + L1 Smoke（bootRun :8100 UP）
```

## Release 訊號

| 腳本 | 通過訊號 |
|------|----------|
| check | `TradingSQLInJection check OK` |
| L0 | `ALL_L0_SMOKE_OK` |
| API | `ALL_API_SMOKE_OK` |
| UI | `ALL_UI_SMOKE_OK` |
| Release | `ALL_RELEASE_GATE_OK` |
