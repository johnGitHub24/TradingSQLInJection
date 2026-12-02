package com.trading.sqli.scope;

/**
 * 【職責】跨組別／角色存取守門的判斷結果物件。
 * <p>【技巧】使用 Java {@code record} 搭配靜態工廠 {@link #allow()} 與 {@link #deny(String, String, String)}，
 * 讓攔截器與單元測試可直接檢驗 {@code allowed}、{@code param}、{@code id} 與 {@code reason}。
 * <p>【概念】對照實務 {@code AccountDecision}：把「允許或拒絕的結構化原因」與 HTTP 回應解耦，方便稽核日誌與測試斷言。
 *
 * @param allowed 是否放行
 * @param param   觸發拒絕的參數名（放行時為 {@code null}）
 * @param id      相關資源 ID（若有）
 * @param reason  拒絕代碼（如 {@code NESTED_BINDING}、{@code MULTI_VALUE}、{@code MISMATCH}、{@code NO_ROOT}、
 *                {@code OUT_OF_SCOPE}、{@code ROLE_NOT_ASSIGNABLE}、{@code ORG_NOT_ALLOWED}）
 */
public record AccountDecision(boolean allowed, String param, String id, String reason) {

    public static final String REASON_NESTED_BINDING = "NESTED_BINDING";
    public static final String REASON_MULTI_VALUE = "MULTI_VALUE";
    public static final String REASON_MISMATCH = "MISMATCH";
    public static final String REASON_NO_ROOT = "NO_ROOT";
    public static final String REASON_OUT_OF_SCOPE = "OUT_OF_SCOPE";
    public static final String REASON_ROLE_NOT_ASSIGNABLE = "ROLE_NOT_ASSIGNABLE";
    public static final String REASON_ORG_NOT_ALLOWED = "ORG_NOT_ALLOWED";

    public static AccountDecision allow() {
        return new AccountDecision(true, null, null, null);
    }

    public static AccountDecision deny(String param, String id, String reason) {
        return new AccountDecision(false, param, id, reason);
    }
}
