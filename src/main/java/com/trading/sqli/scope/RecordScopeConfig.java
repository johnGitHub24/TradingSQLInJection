package com.trading.sqli.scope;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 【職責】Controller 範圍規則註冊表與「白名單上線開關」。
 * <p>【技巧】將 {@link #CONTROLLERS}（所有已定義規則的模組）與 {@link #COVERED_CONTROLLERS}（已驗收啟用攔截的白名單）
 * 分離；像 {@code draftPreview}（對照實務 {@code sw200}）雖已註冊但尚未進白名單，須驗收後逐支打開。
 * <p>【概念】對照實務 {@code RecordScopeConfig}／{@code ApRecordScopeConfig}：集中宣告各模組範圍契約，
 * 搭配契約單元測試防止未驗收模組被誤開或已上線模組被誤關。
 */
public final class RecordScopeConfig {

    /** 單一 Controller 的範圍設定規則。 */
    public record ControllerRule(
            String controllerKey,
            String scopeBeanName,
            String domainName,
            String pathPrefix,
            Set<String> extraReadActions
    ) {
    }

    public static final String CTRL_SCOPED_ACCOUNTS = "scopedAccounts";
    public static final String CTRL_ORDERS_SCOPE = "ordersScope";
    public static final String CTRL_DRAFT_PREVIEW = "draftPreview";

    /** 已註冊的 Controller 範圍規則。 */
    public static final Map<String, ControllerRule> CONTROLLERS;

    /** 正式攔截器白名單上線開關：僅列入者會被 {@link ScopeAccessInterceptor} 攔截。 */
    public static final Set<String> COVERED_CONTROLLERS;

    static {
        Map<String, ControllerRule> rules = new LinkedHashMap<>();
        register(rules, CTRL_SCOPED_ACCOUNTS, "accountAccessService", "ScopedAccount",
                "/api/secure/scoped-accounts", Set.of("list", "options"));
        register(rules, CTRL_ORDERS_SCOPE, "idorOrderService", "DemoOrder",
                "/api/secure/orders", Set.of());
        // 刻意註冊但未進 COVERED_CONTROLLERS：示範「先定義規則、逐支驗收後開白名單」（對照 sw200）
        register(rules, CTRL_DRAFT_PREVIEW, "draftPreviewService", "DraftPreview",
                "/api/secure/draft-preview", Set.of());
        CONTROLLERS = Collections.unmodifiableMap(rules);

        Set<String> covered = new LinkedHashSet<>();
        covered.add(CTRL_SCOPED_ACCOUNTS);
        COVERED_CONTROLLERS = Collections.unmodifiableSet(covered);
    }

    private RecordScopeConfig() {
    }

    private static void register(
            Map<String, ControllerRule> target,
            String controllerKey,
            String scopeBeanName,
            String domainName,
            String pathPrefix,
            Set<String> extraReadActions) {
        target.put(controllerKey, new ControllerRule(
                controllerKey, scopeBeanName, domainName, pathPrefix, Set.copyOf(extraReadActions)));
    }

    /** 判斷指定 Controller 是否已開啟攔截器白名單。 */
    public static boolean isCovered(String controllerKey) {
        return controllerKey != null && COVERED_CONTROLLERS.contains(controllerKey);
    }

    /** 依請求路徑反查對應的 Controller 鍵值；未命中任何已註冊規則時回傳 {@code null}。 */
    public static String resolveControllerKey(String requestUri) {
        if (requestUri == null) {
            return null;
        }
        for (ControllerRule rule : CONTROLLERS.values()) {
            if (requestUri.equals(rule.pathPrefix()) || requestUri.startsWith(rule.pathPrefix() + "/")) {
                return rule.controllerKey();
            }
        }
        return null;
    }
}
