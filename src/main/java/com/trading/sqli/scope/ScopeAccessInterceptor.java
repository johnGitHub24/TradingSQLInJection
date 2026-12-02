package com.trading.sqli.scope;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 【職責】跨組別帳號管理攔截器（對照實務 {@code AccountAccessInterceptor}／{@code RecordAccessInterceptor}）。
 * <p>【技巧】只在命中 {@link RecordScopeConfig#COVERED_CONTROLLERS} 白名單時委派 {@link AccountAccessService#decide}；
 * 保留原始多值 {@code request.getParameterMap()}，拒絕時區分 AJAX／JSON 與一般請求，統一回 403 與「無權限存取此資料」。
 * <p>【概念】攔截器在 Controller 執行前統一守門，不依賴開發者記得在每支 action 手寫 if 檢查；
 * 稽核日誌僅記帳號識別／reason，不記錄密碼或個資。
 */
@Component
public class ScopeAccessInterceptor implements HandlerInterceptor {

    public static final String DENIED_MESSAGE = "無權限存取此資料";

    private static final Logger log = LoggerFactory.getLogger(ScopeAccessInterceptor.class);

    private final AccountAccessService accessService;
    private final ScopedAccountRepository repository;

    public ScopeAccessInterceptor(AccountAccessService accessService, ScopedAccountRepository repository) {
        this.accessService = accessService;
        this.repository = repository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String uri = request.getRequestURI();
        String controllerKey = RecordScopeConfig.resolveControllerKey(uri);
        if (!RecordScopeConfig.isCovered(controllerKey)) {
            return true;
        }

        String actionName = resolveActionName(request, uri);
        Map<String, String[]> params = buildRawParams(request);
        AccountAccessService.CallerContext caller = resolveCaller(request);

        AccountDecision decision = accessService.decide(actionName, params, caller);
        if (decision.allowed()) {
            return true;
        }

        String safeUser = safeCallerName(caller);
        log.warn("SCOPE_ACCESS_DENIED user={} {}/{} param={} id={} reason={}",
                safeUser, controllerKey, actionName, decision.param(), decision.id(), decision.reason());

        writeDeniedResponse(request, response, decision);
        return false;
    }

    /** 依請求路徑與 HTTP 方法推導語意 action 名（供 decide 區分 list／detail／update／assignRole）。 */
    String resolveActionName(HttpServletRequest request, String uri) {
        if (uri.endsWith("/assign-role")) {
            return "assignRole";
        }
        if (uri.endsWith("/update")) {
            return "update";
        }
        if (uri.endsWith("/save")) {
            return "save";
        }
        if (uri.endsWith("/options")) {
            return "options";
        }
        if (uri.matches(".*/scoped-accounts/\\d+$")) {
            return "detail";
        }
        return "list";
    }

    /**
     * 【職責】組裝原始多值參數表：保留 {@code request.getParameterMap()} 原始陣列，並補入 path variable {@code id}。
     */
    @SuppressWarnings("unchecked")
    private Map<String, String[]> buildRawParams(HttpServletRequest request) {
        Map<String, String[]> merged = new LinkedHashMap<>();
        request.getParameterMap().forEach((k, v) -> merged.put(k, v));

        Object attr = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (attr instanceof Map<?, ?> pathVars) {
            Object idVal = pathVars.get("id");
            if (idVal != null) {
                String pathId = String.valueOf(idVal);
                String[] existing = merged.get("id");
                if (existing == null || existing.length == 0) {
                    merged.put("id", new String[]{pathId});
                } else {
                    String[] combined = new String[existing.length + 1];
                    combined[0] = pathId;
                    System.arraycopy(existing, 0, combined, 1, existing.length);
                    merged.put("id", combined);
                }
            }
        }
        return merged;
    }

    /**
     * 【職責】從 Demo 標頭解析呼叫者上下文（支援多角色逗號分隔；未傳角色／組別時依 username 補查種子表）。
     */
    private AccountAccessService.CallerContext resolveCaller(HttpServletRequest request) {
        String user = headerOrNull(request, "X-Demo-User");
        String roleHeader = headerOrNull(request, "X-Demo-Role");
        String orgHeader = headerOrNull(request, "X-Demo-Org");

        List<String> roles;
        if (roleHeader != null) {
            roles = Arrays.stream(roleHeader.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
        } else if (user != null) {
            roles = repository.findAuthoritiesByUsername(user);
        } else {
            roles = List.of();
        }

        Long orgId = parseOrg(orgHeader);
        if (orgId == null && user != null) {
            orgId = repository.findOrgIdByUsername(user).orElse(null);
        }
        return new AccountAccessService.CallerContext(user, roles, orgId);
    }

    private void writeDeniedResponse(
            HttpServletRequest request, HttpServletResponse response, AccountDecision decision) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        if (isAjaxOrJson(request)) {
            response.setContentType("application/json;charset=UTF-8");
            String reason = decision.reason() != null ? decision.reason() : "DENIED";
            String param = decision.param() != null ? escapeJson(decision.param()) : "";
            response.getWriter().write("{\"failed\":\"" + DENIED_MESSAGE
                    + "\",\"reason\":\"" + escapeJson(reason)
                    + "\",\"param\":\"" + param + "\"}");
        } else {
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write(DENIED_MESSAGE);
        }
    }

    private static boolean isAjaxOrJson(HttpServletRequest request) {
        String xhr = request.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equalsIgnoreCase(xhr)) {
            return true;
        }
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }

    private static String safeCallerName(AccountAccessService.CallerContext caller) {
        try {
            return caller != null && caller.username() != null ? caller.username() : "anonymous";
        } catch (RuntimeException ex) {
            return "unknown";
        }
    }

    private static String headerOrNull(HttpServletRequest request, String name) {
        String val = request.getHeader(name);
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private static Long parseOrg(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.toUpperCase()) {
            case "HQ" -> AccountOptionPolicy.ORG_HQ;
            case "NORTH" -> AccountOptionPolicy.ORG_NORTH;
            case "SOUTH" -> AccountOptionPolicy.ORG_SOUTH;
            case "PARTNER" -> AccountOptionPolicy.ORG_PARTNER;
            default -> {
                try {
                    yield Long.parseLong(raw);
                } catch (NumberFormatException ex) {
                    yield null;
                }
            }
        };
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
