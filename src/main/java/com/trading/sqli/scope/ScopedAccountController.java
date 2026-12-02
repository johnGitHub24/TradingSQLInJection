package com.trading.sqli.scope;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 【職責】IDOR／BOLA 進階（角色 × 跨組別範圍控制）Vulnerable vs Secure 成對控制器。
 * <p>【技巧】Secure 全路徑由 {@link ScopeAccessInterceptor} 預先守門，控制器內只需專注業務查詢與回應；
 * 測試寫入用不存在 ID（如 {@code 999999999}）時回傳 {@code dryRun=true}，不破壞種子資料。
 * <p>【概念】展示比「單純驗 owner」更貼近企業實務的多層授權模型：角色階層（ADMIN／HQ／TEAM_LEAD／MEMBER）×
 * 組別邊界（HQ／NORTH／SOUTH／PARTNER）× 排除高階帳號 × 巢狀綁定與參數汙染防禦。
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Scope Access (IDOR/BOLA 進階)", description = "角色 × 跨組別範圍控制：Policy + Interceptor")
public class ScopedAccountController {

    private final ScopedAccountRepository repository;

    public ScopedAccountController(ScopedAccountRepository repository) {
        this.repository = repository;
    }

    // ==================== Vulnerable（刻意未設範圍守門） ====================

    @GetMapping("/vulnerable/scoped-accounts/{id}")
    @Operation(summary = "[Vulnerable] 任意查他人／他組／高階帳號（無角色與組別檢查）")
    public Map<String, Object> vulnerableDetail(@PathVariable long id) {
        Map<String, Object> account = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Map<String, Object> result = new LinkedHashMap<>(account);
        result.put("secureMode", false);
        result.put("warning", "未驗角色階層與組別範圍，直接回傳目標帳號（含他組或高階帳號）");
        return result;
    }

    @PostMapping("/vulnerable/scoped-accounts/update")
    @Operation(summary = "[Vulnerable] 無範圍守門的帳號更新（允許跨組改組織、巢狀欄位與底線參數）")
    public Map<String, Object> vulnerableUpdate(HttpServletRequest request) {
        Map<String, Object> accepted = new LinkedHashMap<>();
        request.getParameterMap().forEach((k, v) -> accepted.put(k, v.length == 1 ? v[0] : Arrays.asList(v)));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("secureMode", false);
        result.put("status", "VULNERABLE_ACCEPTED");
        result.put("acceptedParams", accepted);
        result.put("warning", "未攔截跨組 ID、跨組組織、巢狀關聯（account.org.*）或前導底線參數；實務上會直接改寫帳號或組織主檔");
        return result;
    }

    @PostMapping("/vulnerable/scoped-accounts/assign-role")
    @Operation(summary = "[Vulnerable] 無可指派清單檢查（低階組長可直接指派 ROLE_ADMIN）")
    public Map<String, Object> vulnerableAssignRole(HttpServletRequest request) {
        Map<String, Object> accepted = new LinkedHashMap<>();
        request.getParameterMap().forEach((k, v) -> accepted.put(k, v.length == 1 ? v[0] : Arrays.asList(v)));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("secureMode", false);
        result.put("status", "VULNERABLE_ROLE_ELEVATED");
        result.put("acceptedParams", accepted);
        result.put("warning", "未檢查 assignableAuthorities，低階管理者可將帳號提升為高階角色（權限提升）");
        return result;
    }

    // ==================== Secure（由 ScopeAccessInterceptor 全程守門） ====================

    @GetMapping("/secure/scoped-accounts")
    @Operation(summary = "[Secure] 依角色×組別查詢可見帳號清單（自動排除高階帳號，支援 ?role= 篩選不誤擋）")
    public Map<String, Object> secureList(
            @RequestHeader(value = "X-Demo-User", required = false) String user,
            @RequestHeader(value = "X-Demo-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Demo-Org", required = false) String orgHeader,
            @RequestParam(value = "role", required = false) String roleFilter) {
        CallerResolved resolved = resolveCaller(user, roleHeader, orgHeader);
        List<Map<String, Object>> items = repository.findVisibleAccounts(
                resolved.managerType(), resolved.orgId(), user, roleFilter);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("secureMode", true);
        result.put("managerType", resolved.managerType());
        result.put("callerOrgId", resolved.orgId());
        result.put("roleFilter", roleFilter);
        result.put("count", items.size());
        result.put("accounts", items);
        return result;
    }

    @GetMapping("/secure/scoped-accounts/{id}")
    @Operation(summary = "[Secure] 讀取範圍內帳號（他組或同組高階帳號由攔截器回 403 OUT_OF_SCOPE）")
    public Map<String, Object> secureDetail(@PathVariable long id) {
        Map<String, Object> account = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Map<String, Object> result = new LinkedHashMap<>(account);
        result.put("secureMode", true);
        return result;
    }

    @PostMapping("/secure/scoped-accounts/update")
    @Operation(summary = "[Secure] 更新帳號（攔截巢狀綁定、底線前綴、多值、MISMATCH、跨組組織；同原組織放行）")
    public Map<String, Object> secureUpdate(HttpServletRequest request) {
        String idRaw = firstNonBlank(
                request.getParameter("id"),
                request.getParameter("account.id"),
                request.getParameter("accountId"),
                request.getParameter("sauser.id"));
        String orgRaw = firstNonBlank(
                request.getParameter("account.org"),
                request.getParameter("account.org.id"),
                request.getParameter("sauser.organize"),
                request.getParameter("sauser.organize.id"));

        boolean exists = idRaw != null && idRaw.matches("\\d+")
                && repository.findById(Long.parseLong(idRaw)).isPresent();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("secureMode", true);
        result.put("status", exists ? "UPDATED" : "DRY_RUN_ALLOWED");
        result.put("accountId", idRaw);
        result.put("orgId", orgRaw);
        result.put("dryRun", !exists);
        result.put("message", exists
                ? "已通過八步守門檢查，允許更新"
                : "已通過守門檢查（測試用不存在帳號，未異動資料）");
        return result;
    }

    @PostMapping("/secure/scoped-accounts/assign-role")
    @Operation(summary = "[Secure] 指派角色（攔截高階角色、空角色、MISMATCH、NO_ROOT 與巢狀 role.*）")
    public Map<String, Object> secureAssignRole(HttpServletRequest request) {
        String accountIdRaw = firstNonBlank(
                request.getParameter("accountId"),
                request.getParameter("sauserid"),
                request.getParameter("id"));
        String roleRaw = firstNonBlank(
                request.getParameter("role"),
                request.getParameter("role.id"));
        String resolvedAuthority = repository.resolveRoleAuthority(roleRaw).orElse(roleRaw);
        boolean exists = accountIdRaw != null && accountIdRaw.matches("\\d+")
                && repository.findById(Long.parseLong(accountIdRaw)).isPresent();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("secureMode", true);
        result.put("status", exists ? "ROLE_ASSIGNED" : "DRY_RUN_ALLOWED");
        result.put("accountId", accountIdRaw);
        result.put("assignedAuthority", resolvedAuthority);
        result.put("dryRun", !exists);
        return result;
    }

    @GetMapping("/secure/scoped-accounts/options")
    @Operation(summary = "[Secure] 取得表單下拉選項（與攔截器共用同一份 AccountOptionPolicy）")
    public Map<String, Object> secureOptions(
            @RequestHeader(value = "X-Demo-User", required = false) String user,
            @RequestHeader(value = "X-Demo-Role", required = false) String roleHeader,
            @RequestHeader(value = "X-Demo-Org", required = false) String orgHeader,
            @RequestParam(value = "accountId", required = false) Long editingAccountId) {
        CallerResolved resolved = resolveCaller(user, roleHeader, orgHeader);
        Long currentOrgId = editingAccountId != null
                ? repository.findById(editingAccountId).map(m -> ((Number) m.get("orgId")).longValue()).orElse(null)
                : null;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("secureMode", true);
        result.put("managerType", resolved.managerType());
        result.put("assignableRoles", repository.findAssignableRoleOptions(resolved.managerType()));
        result.put("orgOptions", repository.findOrgOptions(resolved.managerType(), resolved.orgId(), currentOrgId));
        result.put("higherAuthoritiesExcluded", AccountOptionPolicy.higherAuthorities(resolved.managerType()));
        return result;
    }

    private CallerResolved resolveCaller(String user, String roleHeader, String orgHeader) {
        List<String> roles = (roleHeader != null && !roleHeader.isBlank())
                ? Arrays.stream(roleHeader.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList()
                : repository.findAuthoritiesByUsername(user);
        String managerType = AccountOptionPolicy.managerType(roles);
        Long orgId = parseOrg(orgHeader);
        if (orgId == null && user != null && !user.isBlank()) {
            orgId = repository.findOrgIdByUsername(user).orElse(null);
        }
        return new CallerResolved(managerType, orgId);
    }

    private static Long parseOrg(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return switch (raw.trim().toUpperCase()) {
            case "HQ" -> AccountOptionPolicy.ORG_HQ;
            case "NORTH" -> AccountOptionPolicy.ORG_NORTH;
            case "SOUTH" -> AccountOptionPolicy.ORG_SOUTH;
            case "PARTNER" -> AccountOptionPolicy.ORG_PARTNER;
            default -> raw.trim().matches("\\d+") ? Long.parseLong(raw.trim()) : null;
        };
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    private record CallerResolved(String managerType, Long orgId) {
    }
}
