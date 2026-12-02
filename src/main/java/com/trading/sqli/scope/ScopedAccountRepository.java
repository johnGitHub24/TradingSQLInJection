package com.trading.sqli.scope;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 【職責】跨組別帳號、角色、組別資料查詢與列表範圍 SQL（對照 {@code permissionCriteria}）。
 * <p>【技巧】{@link #findVisibleAccounts} 與 {@link #inListScope} 共用同一套由高到低的範圍條件與
 * {@link AccountOptionPolicy#notHigherSql(String, String)}，且 {@code !checkPermission} 放在所有分支外統一保底
 * {@code 1 = 0}，杜絕 switch／if 漏分支造成的全表放行 bug。
 * <p>【概念】單筆存取控制直接重用列表範圍條件（Single Source of Truth），確保「列表看不到的帳號，單筆 URL 也進不去」。
 */
@Repository
public class ScopedAccountRepository {

    private final JdbcTemplate jdbc;

    public ScopedAccountRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 依帳號 ID 讀取基本資料（不帶權限範圍，供 Vulnerable 與內部比對用）。 */
    public Optional<Map<String, Object>> findById(long accountId) {
        List<Map<String, Object>> rows = jdbc.query(
                """
                SELECT a.id, a.username, a.display_name, a.org_id, o.code AS org_code, o.name AS org_name,
                       a.status,
                       (SELECT r.authority FROM scoped_account_roles sr
                        JOIN demo_roles r ON r.id = sr.role_id
                        WHERE sr.account_id = a.id ORDER BY r.id ASC LIMIT 1) AS authority
                FROM scoped_accounts a
                LEFT JOIN demo_orgs o ON o.id = a.org_id
                WHERE a.id = ?
                """,
                (rs, rowNum) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", rs.getLong("id"));
                    m.put("username", rs.getString("username"));
                    m.put("displayName", rs.getString("display_name"));
                    m.put("orgId", rs.getLong("org_id"));
                    m.put("orgCode", rs.getString("org_code"));
                    m.put("orgName", rs.getString("org_name"));
                    m.put("status", rs.getString("status"));
                    m.put("authority", rs.getString("authority"));
                    return m;
                },
                accountId);
        return rows.stream().findFirst();
    }

    /** 依帳號名稱查出呼叫者的組別 ID（未指定 X-Demo-Org header 時補齊上下文）。 */
    public Optional<Long> findOrgIdByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        List<Long> ids = jdbc.query(
                "SELECT org_id FROM scoped_accounts WHERE username = ?",
                (rs, rowNum) -> rs.getLong("org_id"),
                username);
        return ids.stream().findFirst();
    }

    /** 依帳號名稱查出呼叫者的角色清單（未指定 X-Demo-Role header 時補齊上下文）。 */
    public List<String> findAuthoritiesByUsername(String username) {
        if (username == null || username.isBlank()) {
            return List.of();
        }
        return jdbc.query(
                """
                SELECT r.authority FROM scoped_account_roles sr
                JOIN demo_roles r ON r.id = sr.role_id
                JOIN scoped_accounts a ON a.id = sr.account_id
                WHERE a.username = ?
                ORDER BY r.id ASC
                """,
                (rs, rowNum) -> rs.getString("authority"),
                username);
    }

    /** 判斷角色關聯紀錄是否存在（用來區分「紀錄不存在」與「存在但 account_id 為 null 的 NO_ROOT」）。 */
    public boolean roleLinkExists(long roleLinkId) {
        Integer cnt = jdbc.queryForObject(
                "SELECT COUNT(*) FROM scoped_account_roles WHERE id = ?",
                Integer.class, roleLinkId);
        return cnt != null && cnt > 0;
    }

    /** 依角色關聯 ID 反查其所屬帳號 ID（可能為 null，對應孤兒紀錄 NO_ROOT）。 */
    public Long findRoleLinkAccountId(long roleLinkId) {
        List<Long> ids = jdbc.query(
                "SELECT account_id FROM scoped_account_roles WHERE id = ?",
                (rs, rowNum) -> {
                    long v = rs.getLong("account_id");
                    return rs.wasNull() ? null : v;
                },
                roleLinkId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    /** 依角色 ID 或角色名稱解析出標準 authority（支援前端傳 role=1 或 role=ROLE_ADMIN）。 */
    public Optional<String> resolveRoleAuthority(String rawRole) {
        if (rawRole == null || rawRole.isBlank()) {
            return Optional.empty();
        }
        String trimmed = rawRole.trim();
        if (trimmed.matches("\\d+")) {
            List<String> list = jdbc.query(
                    "SELECT authority FROM demo_roles WHERE id = ?",
                    (rs, rowNum) -> rs.getString("authority"),
                    Long.parseLong(trimmed));
            return list.stream().findFirst();
        }
        List<String> list = jdbc.query(
                "SELECT authority FROM demo_roles WHERE authority = ?",
                (rs, rowNum) -> rs.getString("authority"),
                trimmed);
        return list.stream().findFirst();
    }

    /**
     * 【職責】列表範圍查詢（對照 {@code permissionCriteria}）。
     * <p>【技巧】由高到低檢查管理者類型並加掛 {@link AccountOptionPolicy#notHigherSql(String, String)}；
     * 若無任何分支通過，{@code !checkPermission} 統一補 {@code 1 = 0} 保底拒絕。
     *
     * @param managerType    呼叫者管理者類型
     * @param callerOrgId    呼叫者組別 ID
     * @param callerUsername 呼叫者帳號名
     * @param roleFilter     列表查詢篩選角色（可為 null；不會影響權限邊界）
     * @return 範圍內可見帳號清單
     */
    public List<Map<String, Object>> findVisibleAccounts(
            String managerType, Long callerOrgId, String callerUsername, String roleFilter) {
        ScopeSql scopeSql = buildScopeWhere(managerType, callerOrgId, callerUsername);
        StringBuilder sql = new StringBuilder("""
                SELECT a.id, a.username, a.display_name, a.org_id, o.code AS org_code, o.name AS org_name,
                       a.status,
                       (SELECT r.authority FROM scoped_account_roles sr
                        JOIN demo_roles r ON r.id = sr.role_id
                        WHERE sr.account_id = a.id ORDER BY r.id ASC LIMIT 1) AS authority
                FROM scoped_accounts a
                LEFT JOIN demo_orgs o ON o.id = a.org_id
                WHERE\s""");
        sql.append(scopeSql.where());
        List<Object> args = new ArrayList<>(scopeSql.args());

        if (roleFilter != null && !roleFilter.isBlank()) {
            sql.append(" AND EXISTS (SELECT 1 FROM scoped_account_roles sr_f "
                    + "JOIN demo_roles r_f ON r_f.id = sr_f.role_id "
                    + "WHERE sr_f.account_id = a.id AND r_f.authority = ?)");
            args.add(roleFilter.trim());
        }
        sql.append(" ORDER BY a.id ASC");

        return jdbc.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", rs.getLong("id"));
            m.put("username", rs.getString("username"));
            m.put("displayName", rs.getString("display_name"));
            m.put("orgId", rs.getLong("org_id"));
            m.put("orgCode", rs.getString("org_code"));
            m.put("orgName", rs.getString("org_name"));
            m.put("status", rs.getString("status"));
            m.put("authority", rs.getString("authority"));
            return m;
        }, args.toArray());
    }

    /**
     * 【職責】判斷目標帳號是否落在呼叫者的列表範圍內（對照 §4.2 {@code inListScope}）。
     * <p>【技巧】直接重用 {@link #buildScopeWhere}，絕不帶入請求的篩選參數，再加 {@code AND a.id = ?}。
     */
    public boolean inListScope(String managerType, Long callerOrgId, String callerUsername, long targetAccountId) {
        ScopeSql scopeSql = buildScopeWhere(managerType, callerOrgId, callerUsername);
        String sql = "SELECT COUNT(*) FROM scoped_accounts a LEFT JOIN demo_orgs o ON o.id = a.org_id WHERE "
                + scopeSql.where() + " AND a.id = ?";
        List<Object> args = new ArrayList<>(scopeSql.args());
        args.add(targetAccountId);
        Integer count = jdbc.queryForObject(sql, Integer.class, args.toArray());
        return count != null && count > 0;
    }

    /**
     * 【職責】回傳依 Policy 過濾後的可指派角色清單（供表單下拉與前端展示）。
     */
    public List<Map<String, Object>> findAssignableRoleOptions(String managerType) {
        Set<String> allowed = AccountOptionPolicy.assignableAuthorities(managerType);
        List<Map<String, Object>> all = jdbc.query(
                "SELECT id, authority, label FROM demo_roles ORDER BY id ASC",
                (rs, rowNum) -> Map.of(
                        "id", rs.getLong("id"),
                        "authority", rs.getString("authority"),
                        "label", rs.getString("label")));
        if (allowed == null) {
            return all;
        }
        return all.stream().filter(r -> allowed.contains(r.get("authority"))).toList();
    }

    /**
     * 【職責】回傳依 Policy 過濾後的可選組別（組織）清單（供表單下拉；可補入帳號目前原組織避免存檔被誤改）。
     */
    public List<Map<String, Object>> findOrgOptions(String managerType, Long callerOrgId, Long includeCurrentOrgId) {
        Set<Long> allowed = AccountOptionPolicy.allowedOrgIds(managerType, callerOrgId);
        List<Map<String, Object>> all = jdbc.query(
                "SELECT id, code, name FROM demo_orgs WHERE is_del = FALSE ORDER BY id ASC",
                (rs, rowNum) -> Map.of(
                        "id", rs.getLong("id"),
                        "code", rs.getString("code"),
                        "name", rs.getString("name")));
        if (allowed == null) {
            return all;
        }
        return all.stream()
                .filter(o -> {
                    Long id = (Long) o.get("id");
                    return allowed.contains(id) || (includeCurrentOrgId != null && includeCurrentOrgId.equals(id));
                })
                .toList();
    }

    /**
     * 【職責】建立「角色 × 組別 × 排除高階帳號」的核心 WHERE 條件（由高到低分支 + 外部保底）。
     */
    private ScopeSql buildScopeWhere(String managerType, Long callerOrgId, String callerUsername) {
        boolean checkPermission = false;
        StringBuilder where = new StringBuilder("1 = 1");
        List<Object> args = new ArrayList<>();

        if (AccountOptionPolicy.TYPE_ADMIN.equals(managerType)) {
            // 系統管理員：不加限制，一定放最前面
            checkPermission = true;
        } else if (AccountOptionPolicy.TYPE_HQ.equals(managerType)) {
            // 總部管理員：管總部＋北區＋南區，並排除高階（ROLE_ADMIN）
            where.append(" AND a.org_id IN (?, ?, ?)");
            args.add(AccountOptionPolicy.ORG_HQ);
            args.add(AccountOptionPolicy.ORG_NORTH);
            args.add(AccountOptionPolicy.ORG_SOUTH);
            where.append(" AND ").append(AccountOptionPolicy.notHigherSql(AccountOptionPolicy.TYPE_HQ, "a"));
            checkPermission = true;
        } else if (AccountOptionPolicy.TYPE_TEAM_LEAD.equals(managerType) && callerOrgId != null) {
            // 組別管理員：只看自己所屬組別，且排除高階（ROLE_ADMIN／ROLE_HQ_MANAGER）
            where.append(" AND a.org_id = ?");
            args.add(callerOrgId);
            where.append(" AND ").append(AccountOptionPolicy.notHigherSql(AccountOptionPolicy.TYPE_TEAM_LEAD, "a"));
            checkPermission = true;
        } else if (AccountOptionPolicy.TYPE_MEMBER.equals(managerType)
                && callerUsername != null && !callerUsername.isBlank()) {
            // 一般組員：只能看自己，且排除高階
            where.append(" AND a.username = ?");
            args.add(callerUsername);
            where.append(" AND ").append(AccountOptionPolicy.notHigherSql(AccountOptionPolicy.TYPE_MEMBER, "a"));
            checkPermission = true;
        }

        // 一定要放在分支外面保底：沒命中任何合法角色條件一律回空集
        if (!checkPermission) {
            where.append(" AND 1 = 0");
        }
        return new ScopeSql(where.toString(), args);
    }

    private record ScopeSql(String where, List<Object> args) {
    }
}
