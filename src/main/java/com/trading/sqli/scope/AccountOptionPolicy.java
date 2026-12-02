package com.trading.sqli.scope;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 【職責】角色階層、可指派角色清單、可選組別（組織）與應排除高階角色的單一規則來源（純 static）。
 * <p>【技巧】由高到低判斷 {@link #managerType(Collection)}，並用 {@link Collections#unmodifiableSet(Set)}
 * 防呼叫端誤改；{@link #notHigherSql(String, String)} 只拼接本類常數，絕不接使用者輸入。
 * <p>【概念】對照實務 {@code AccountOptionPolicy}：列表範圍、表單下拉選單、攔截器守門全部共用這份 Policy，
 * 避免「畫面看得到、後端漏擋」或「各處角色優先序不一致」的漂移漏洞。
 */
public final class AccountOptionPolicy {

    /** 系統管理員：跨組不設限、可指派任意角色。 */
    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    /** 總部管理員：管理總部與南北區，但排除系統管理員。 */
    public static final String ROLE_HQ_MANAGER = "ROLE_HQ_MANAGER";
    /** 組別管理員：僅管所屬組別（北區／南區），且排除高階帳號。 */
    public static final String ROLE_TEAM_LEAD = "ROLE_TEAM_LEAD";
    /** 一般組員：僅能看自己，無指派權。 */
    public static final String ROLE_MEMBER = "ROLE_MEMBER";

    /** 管理者類型常數（由高到低）。 */
    public static final String TYPE_ADMIN = "ADMIN";
    public static final String TYPE_HQ = "HQ";
    public static final String TYPE_TEAM_LEAD = "TEAM_LEAD";
    public static final String TYPE_MEMBER = "MEMBER";

    /** 固定組織（組別）ID 常數，SQL 與下拉選單統一引用。 */
    public static final long ORG_HQ = 10L;
    public static final long ORG_NORTH = 20L;
    public static final long ORG_SOUTH = 30L;
    public static final long ORG_PARTNER = 40L;

    private static final Set<String> HQ_ASSIGNABLE = unmodifiableOrdered(ROLE_TEAM_LEAD, ROLE_MEMBER);
    private static final Set<String> TEAM_LEAD_ASSIGNABLE = unmodifiableOrdered(ROLE_MEMBER);

    private static final Set<String> HQ_HIGHER = unmodifiableOrdered(ROLE_ADMIN);
    private static final Set<String> TEAM_LEAD_HIGHER = unmodifiableOrdered(ROLE_ADMIN, ROLE_HQ_MANAGER);
    private static final Set<String> MEMBER_HIGHER = unmodifiableOrdered(ROLE_ADMIN, ROLE_HQ_MANAGER, ROLE_TEAM_LEAD);

    private static final Set<Long> HQ_ORGS = unmodifiableOrdered(ORG_HQ, ORG_NORTH, ORG_SOUTH);

    private AccountOptionPolicy() {
    }

    /**
     * 【職責】依角色集合由高到低判定管理者類型。
     * <p>【技巧】同時擁有多個角色時固定取最高階，確保列表、下拉與守門順序一致。
     *
     * @param authorities 呼叫者擁有的角色集合
     * @return {@code ADMIN}／{@code HQ}／{@code TEAM_LEAD}／{@code MEMBER}，或 {@code null}
     */
    public static String managerType(Collection<String> authorities) {
        if (authorities == null || authorities.isEmpty()) {
            return null;
        }
        Set<String> normalized = authorities.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .collect(Collectors.toSet());
        if (normalized.contains(ROLE_ADMIN)) {
            return TYPE_ADMIN;
        }
        if (normalized.contains(ROLE_HQ_MANAGER)) {
            return TYPE_HQ;
        }
        if (normalized.contains(ROLE_TEAM_LEAD)) {
            return TYPE_TEAM_LEAD;
        }
        if (normalized.contains(ROLE_MEMBER)) {
            return TYPE_MEMBER;
        }
        return null;
    }

    /**
     * 【職責】回傳該管理者類型可指派的角色集合。
     * <p>【技巧】{@code ADMIN} 回傳 {@code null} 代表不限制；其餘皆回傳不可修改集合，{@code null} 類型回空集合。
     *
     * @param type {@link #managerType(Collection)} 結果
     * @return 可指派角色集合，或 {@code null}（僅 ADMIN）
     */
    public static Set<String> assignableAuthorities(String type) {
        if (type == null) {
            return Collections.emptySet();
        }
        return switch (type) {
            case TYPE_ADMIN -> null;
            case TYPE_HQ -> HQ_ASSIGNABLE;
            case TYPE_TEAM_LEAD -> TEAM_LEAD_ASSIGNABLE;
            default -> Collections.emptySet();
        };
    }

    /**
     * 【職責】回傳該管理者類型必須排除的高階角色清單（不可修改）。
     * <p>【概念】防止同組織內「低階管理員編輯或停用高階管理員」（例如北區組長不能動北區系統維運帳號）。
     *
     * @param type 管理者類型
     * @return 應排除的高階角色集合
     */
    public static Set<String> higherAuthorities(String type) {
        if (TYPE_ADMIN.equals(type)) {
            return Collections.emptySet();
        }
        if (TYPE_HQ.equals(type)) {
            return HQ_HIGHER;
        }
        if (TYPE_TEAM_LEAD.equals(type)) {
            return TEAM_LEAD_HIGHER;
        }
        return MEMBER_HIGHER;
    }

    /**
     * 【職責】回傳該管理者類型在建立／變更帳號時可選的組別（組織）ID 清單。
     * <p>【技巧】{@code ADMIN} 回 {@code null} 代表全組別不設限；{@code TEAM_LEAD} 僅能選自己所屬組別。
     *
     * @param type        管理者類型
     * @param callerOrgId 呼叫者所屬組別 ID
     * @return 允許的組織 ID 不可修改集合，或 {@code null}（ADMIN）
     */
    public static Set<Long> allowedOrgIds(String type, Long callerOrgId) {
        if (type == null) {
            return Collections.emptySet();
        }
        return switch (type) {
            case TYPE_ADMIN -> null;
            case TYPE_HQ -> HQ_ORGS;
            case TYPE_TEAM_LEAD -> callerOrgId != null ? Set.of(callerOrgId) : Collections.emptySet();
            default -> Collections.emptySet();
        };
    }

    /**
     * 【職責】組出「排除高階角色帳號」的 SQL 條件片段（對照 Hibernate {@code sqlRestriction}）。
     * <p>【技巧】IN 清單只來自本類常數 {@link #higherAuthorities(String)}，並校驗 {@code alias} 僅為合法識別字，
     * 確保零 SQL Injection 風險。
     *
     * @param type  管理者類型
     * @param alias 主表別名（如 {@code a}）
     * @return 可直接併入 WHERE 的布林條件
     */
    public static String notHigherSql(String type, String alias) {
        if (alias == null || !alias.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("Invalid SQL alias: " + alias);
        }
        Set<String> higher = higherAuthorities(type);
        if (higher.isEmpty()) {
            return "1 = 1";
        }
        String inClause = higher.stream()
                .map(r -> "'" + r + "'")
                .collect(Collectors.joining(", "));
        return "NOT EXISTS (SELECT 1 FROM scoped_account_roles sr "
                + "JOIN demo_roles r ON r.id = sr.role_id "
                + "WHERE sr.account_id = " + alias + ".id "
                + "AND r.authority IN (" + inClause + "))";
    }

    @SafeVarargs
    private static <T> Set<T> unmodifiableOrdered(T... items) {
        Set<T> set = new LinkedHashSet<>();
        Collections.addAll(set, items);
        return Collections.unmodifiableSet(set);
    }
}
