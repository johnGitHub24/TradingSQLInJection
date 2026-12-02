package com.trading.sqli.scope;

import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 【職責】跨組別／角色存取守門核心服務（對照實務 {@code AccountAccessService.decide()}）。
 * <p>【技巧】嚴格照八步順序檢查，並將所有外部資料存取方法設為 {@code protected}，
 * 讓單元測試可直接以 Mockito Spy／子類替換（不起 DB 也能測完所有邊界條件）。
 * <p>【概念】每一條檢查都對應一個真實滲透／越權漏洞：巢狀關聯竄改、底線前綴繞過、多值覆寫、
 * 雙來源 ID 混用（MISMATCH）、孤兒關聯（NO_ROOT）、跨組／高階帳號存取（OUT_OF_SCOPE）、
 * 權限提升指派（ROLE_NOT_ASSIGNABLE）與跨組改組織（ORG_NOT_ALLOWED）。
 */
@Service
public class AccountAccessService {

    /** 呼叫者上下文（由攔截器從標頭／登入態組出，不寫入個資）。 */
    public record CallerContext(String username, Collection<String> roles, Long orgId) {
    }

    /** 受檢的單值參數清單（多值一律擋 MULTI_VALUE）。 */
    private static final Set<String> SINGLE_VALUE_PARAMS = Set.of(
            "id", "account.id", "accountId", "sauser.id", "sauserid",
            "roleLinkId", "sauserOrgRoleId",
            "role", "role.id",
            "account.org", "account.org.id", "sauser.organize", "sauser.organize.id"
    );

    /** 受保護的巢狀關聯前綴（僅允許 base 或 base.id，且不許帶前導底線）。 */
    private static final List<String> NESTED_BASES = List.of("account.org", "sauser.organize", "role");

    private final ScopedAccountRepository repository;

    public AccountAccessService(ScopedAccountRepository repository) {
        this.repository = repository;
    }

    /**
     * 【職責】執行八步越權檢查，回傳 {@link AccountDecision}。
     * <p>【技巧】務必傳入原始多值 {@code Map<String, String[]>}（不可先壓扁成單值 Map），
     * 才能抓到 {@code MULTI_VALUE} 參數汙染攻擊。
     *
     * @param actionName 動作名稱（如 {@code list}、{@code detail}、{@code save}、{@code update}、{@code assignRole}）
     * @param params     請求原始參數表（含 path variable 補入的 {@code id}）
     * @param caller     呼叫者角色與組別上下文
     * @return 允許或含結構化原因的拒絕決策
     */
    public AccountDecision decide(String actionName, Map<String, String[]> params, CallerContext caller) {
        Map<String, String[]> safeParams = params != null ? params : Map.of();
        Collection<String> roles = currentRoles(caller);
        String type = AccountOptionPolicy.managerType(roles);
        Long callerOrgId = caller != null ? caller.orgId() : null;
        String callerUser = caller != null ? caller.username() : null;

        // 1 & 2. 巢狀關聯綁定一律擋（連 ADMIN 也擋！）
        AccountDecision nestedDeny = checkNestedBinding(safeParams);
        if (nestedDeny != null) {
            return nestedDeny;
        }

        // 3. 受檢參數有多個值就擋（防檢查拿第一個值、綁定吃第二個值）
        AccountDecision multiDeny = checkMultiValue(safeParams);
        if (multiDeny != null) {
            return multiDeny;
        }

        // 4. 收集多來源帳號 ID：不一致擋 MISMATCH；子紀錄無根擋 NO_ROOT
        IdCollectionResult idResult = collectAccountIds(safeParams);
        if (idResult.deny != null) {
            return idResult.deny;
        }
        Long targetAccountId = idResult.targetAccountId;

        // 5. 帳號範圍：帳號存在且非 ADMIN 時，重用列表範圍條件檢查（含排除高階帳號）
        Map<String, Object> targetAccount = null;
        if (targetAccountId != null) {
            targetAccount = loadAccount(targetAccountId).orElse(null);
            if (targetAccount != null && !AccountOptionPolicy.TYPE_ADMIN.equals(type)) {
                if (!inListScope(type, callerOrgId, callerUser, targetAccountId)) {
                    return AccountDecision.deny("id", String.valueOf(targetAccountId),
                            AccountDecision.REASON_OUT_OF_SCOPE);
                }
            }
        }

        // 6. 角色可選值：只在指派角色 action 檢查（列表 filter 帶 role 不可誤擋）
        if (isRoleAssignAction(actionName)) {
            AccountDecision roleDeny = checkAssignableRole(type, safeParams);
            if (roleDeny != null) {
                return roleDeny;
            }
        }

        // 7. 組織可選值：只在 save／update 檢查；update 且與帳號原組織相同直接放行
        if (isSaveOrUpdateAction(actionName)) {
            AccountDecision orgDeny = checkAllowedOrg(actionName, type, callerOrgId, targetAccount, safeParams);
            if (orgDeny != null) {
                return orgDeny;
            }
        }

        // 8. 全部通過才放行
        return AccountDecision.allow();
    }

    /**
     * 【職責】第 2 步：偵測巢狀關聯欄位綁定與前導底線繞過（連 ADMIN 也擋）。
     * <p>【技巧】依 {@code .} 切段、每段剝除開頭所有 {@code _} 後再比對 {@code base.<field>}，
     * 能同時抓出 {@code _account.org.isDel}、{@code account._org.isDel}、{@code _role.id}、{@code _account.org}。
     */
    private AccountDecision checkNestedBinding(Map<String, String[]> params) {
        for (String rawKey : params.keySet()) {
            if (rawKey == null || rawKey.isBlank()) {
                continue;
            }
            String[] segments = rawKey.split("\\.", -1);
            boolean hasLeadingUnderscore = false;
            StringBuilder normalized = new StringBuilder();
            for (int i = 0; i < segments.length; i++) {
                String seg = segments[i];
                if (seg.startsWith("_")) {
                    hasLeadingUnderscore = true;
                }
                String stripped = stripLeadingUnderscores(seg);
                if (i > 0) {
                    normalized.append('.');
                }
                normalized.append(stripped);
            }
            String normKey = normalized.toString();

            for (String base : NESTED_BASES) {
                boolean isBaseOrId = normKey.equals(base) || normKey.equals(base + ".id");
                boolean isNestedField = normKey.startsWith(base + ".") && !normKey.equals(base + ".id");
                if (isNestedField || (isBaseOrId && hasLeadingUnderscore)) {
                    return AccountDecision.deny(rawKey, null, AccountDecision.REASON_NESTED_BINDING);
                }
            }
        }
        return null;
    }

    /** 【職責】第 3 步：受檢參數若出現多個值（長度 > 1）一律擋下；長度 1 放行。 */
    private AccountDecision checkMultiValue(Map<String, String[]> params) {
        for (String key : SINGLE_VALUE_PARAMS) {
            String[] values = params.get(key);
            if (values != null && values.length > 1) {
                return AccountDecision.deny(key, null, AccountDecision.REASON_MULTI_VALUE);
            }
        }
        return null;
    }

    /** 【職責】第 4 步：從多個參數來源與子紀錄反查收集帳號 ID，驗證唯一性與根存在性。 */
    private IdCollectionResult collectAccountIds(Map<String, String[]> params) {
        Set<Long> collected = new LinkedHashSet<>();
        for (String key : List.of("id", "account.id", "accountId", "sauser.id", "sauserid")) {
            Long parsed = parseLongOrNull(singleValue(params, key));
            if (parsed != null) {
                collected.add(parsed);
            }
        }

        for (String linkKey : List.of("roleLinkId", "sauserOrgRoleId")) {
            String rawLink = singleValue(params, linkKey);
            Long linkId = parseLongOrNull(rawLink);
            if (linkId != null && roleLinkExists(linkId)) {
                Long parentAccountId = loadRoleLinkAccountId(linkId);
                if (parentAccountId == null) {
                    return new IdCollectionResult(null,
                            AccountDecision.deny(linkKey, rawLink, AccountDecision.REASON_NO_ROOT));
                }
                collected.add(parentAccountId);
            }
        }

        if (collected.size() > 1) {
            return new IdCollectionResult(null,
                    AccountDecision.deny("id", collected.toString(), AccountDecision.REASON_MISMATCH));
        }
        Long target = collected.isEmpty() ? null : collected.iterator().next();
        return new IdCollectionResult(target, null);
    }

    /** 【職責】第 6 步：驗證指派角色是否落在可指派清單內（支援 {@code role} 與 {@code role.id}）。 */
    private AccountDecision checkAssignableRole(String type, Map<String, String[]> params) {
        String paramName = params.containsKey("role.id") ? "role.id" : "role";
        String rawRole = singleValue(params, paramName);
        if (rawRole == null || rawRole.isBlank()) {
            return AccountDecision.deny(paramName, rawRole, AccountDecision.REASON_ROLE_NOT_ASSIGNABLE);
        }
        String authority = resolveRoleAuthority(rawRole).orElse(null);
        if (authority == null) {
            return AccountDecision.deny(paramName, rawRole, AccountDecision.REASON_ROLE_NOT_ASSIGNABLE);
        }
        Set<String> assignable = AccountOptionPolicy.assignableAuthorities(type);
        if (assignable != null && !assignable.contains(authority)) {
            return AccountDecision.deny(paramName, rawRole, AccountDecision.REASON_ROLE_NOT_ASSIGNABLE);
        }
        return null;
    }

    /** 【職責】第 7 步：驗證建立／變更時的組別是否允許；update 且未變更原組別時放行。 */
    private AccountDecision checkAllowedOrg(
            String actionName,
            String type,
            Long callerOrgId,
            Map<String, Object> targetAccount,
            Map<String, String[]> params) {
        String paramName = firstPresentKey(params, "account.org.id", "account.org", "sauser.organize.id", "sauser.organize");
        if (paramName == null) {
            return null;
        }
        String rawOrg = singleValue(params, paramName);
        Long submittedOrgId = parseLongOrNull(rawOrg);
        if (submittedOrgId == null) {
            return AccountDecision.deny(paramName, rawOrg, AccountDecision.REASON_ORG_NOT_ALLOWED);
        }

        // update 時若與帳號目前的組織相同，直接放行（避免原組織不在下拉清單時存檔被誤擋）
        if ("update".equals(actionName) && targetAccount != null) {
            Object currentOrg = targetAccount.get("orgId");
            if (currentOrg instanceof Number n && n.longValue() == submittedOrgId) {
                return null;
            }
        }

        Set<Long> allowedOrgs = allowedOrgIds(type, callerOrgId);
        if (allowedOrgs != null && !allowedOrgs.contains(submittedOrgId)) {
            return AccountDecision.deny(paramName, rawOrg, AccountDecision.REASON_ORG_NOT_ALLOWED);
        }
        return null;
    }

    private boolean isRoleAssignAction(String actionName) {
        return "assignRole".equals(actionName)
                || "saveSauserOrgRole".equals(actionName)
                || "updateSauserOrgRole".equals(actionName);
    }

    private boolean isSaveOrUpdateAction(String actionName) {
        return "save".equals(actionName) || "update".equals(actionName);
    }

    private static String stripLeadingUnderscores(String s) {
        int idx = 0;
        while (idx < s.length() && s.charAt(idx) == '_') {
            idx++;
        }
        return s.substring(idx);
    }

    private static String singleValue(Map<String, String[]> params, String key) {
        String[] values = params.get(key);
        if (values == null || values.length == 0) {
            return null;
        }
        return values[0];
    }

    private static String firstPresentKey(Map<String, String[]> params, String... keys) {
        for (String k : keys) {
            if (params.containsKey(k)) {
                return k;
            }
        }
        return null;
    }

    private static Long parseLongOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // ---- 以下可替換點皆設為 protected，供單元測試 Spy 替換 ----

    protected Collection<String> currentRoles(CallerContext caller) {
        return caller != null && caller.roles() != null ? caller.roles() : List.of();
    }

    protected Optional<Map<String, Object>> loadAccount(long accountId) {
        return repository.findById(accountId);
    }

    protected boolean roleLinkExists(long roleLinkId) {
        return repository.roleLinkExists(roleLinkId);
    }

    protected Long loadRoleLinkAccountId(long roleLinkId) {
        return repository.findRoleLinkAccountId(roleLinkId);
    }

    protected Optional<String> resolveRoleAuthority(String rawRole) {
        return repository.resolveRoleAuthority(rawRole);
    }

    protected Set<Long> allowedOrgIds(String type, Long callerOrgId) {
        return AccountOptionPolicy.allowedOrgIds(type, callerOrgId);
    }

    protected boolean inListScope(String type, Long callerOrgId, String callerUsername, long targetAccountId) {
        return repository.inListScope(type, callerOrgId, callerUsername, targetAccountId);
    }

    private record IdCollectionResult(Long targetAccountId, AccountDecision deny) {
    }
}
