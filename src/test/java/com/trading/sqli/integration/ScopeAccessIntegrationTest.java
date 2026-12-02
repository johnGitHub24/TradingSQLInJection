package com.trading.sqli.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 【職責】SCOPE-003～008 端對端整合測試：以真 H2 種子與真 {@code ScopeAccessInterceptor} 驗證角色 × 跨組別控制。
 * <p>【技巧】完整重現「列表範圍筆數驗證」與「瀏覽器 Console 越權驗收 9 劇本」（對照組 200＋所有越權 403 且含「無權限存取此資料」）。
 * <p>【概念】同時驗 Vulnerable 確實可越權、Secure 確實擋住且不誤擋合法請求（含列表 {@code ?role=} 篩選與原組織未變更新）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@DisplayName("角色×跨組別範圍控制 整合測試 (SCOPE-003~008)")
class ScopeAccessIntegrationTest {

    private static final String DENIED_MSG = "無權限存取此資料";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("SCOPE-003：列表範圍依角色排除高階帳號，且帶 ?role= 篩選不被誤擋")
    void listScope_excludesHigherRoles_andAllowsRoleFilter() throws Exception {
        // ADMIN：全 8 筆（201~208）
        mockMvc.perform(get("/api/secure/scoped-accounts")
                        .header("X-Demo-User", "sys_admin")
                        .header("X-Demo-Role", "ROLE_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(8));

        // HQ（總部管理員）：HQ+NORTH+SOUTH 共 7 筆，排除 2 位 ROLE_ADMIN(201,207) → 剩 5 筆
        mockMvc.perform(get("/api/secure/scoped-accounts")
                        .header("X-Demo-User", "hq_mgr")
                        .header("X-Demo-Role", "ROLE_HQ_MANAGER")
                        .header("X-Demo-Org", "HQ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(5));

        // 北區組長：NORTH 共 3 筆(203,204,207)，排除北區 ROLE_ADMIN(207) → 剩 2 筆
        mockMvc.perform(get("/api/secure/scoped-accounts")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));

        // 列表篩選帶 ?role=ROLE_MEMBER（不能被 assignRole 規則誤擋）→ 1 筆 (204)
        mockMvc.perform(get("/api/secure/scoped-accounts")
                        .param("role", "ROLE_MEMBER")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accounts", hasSize(1)))
                .andExpect(jsonPath("$.accounts[0].id").value(204));
    }

    @Test
    @DisplayName("SCOPE-003：北區組長對照組 204 回 200；查同組高階 207 或跨組南區 206 皆 403 OUT_OF_SCOPE")
    void detail_controlGroup200_crossGroupAndHigherRole403() throws Exception {
        // Vulnerable：無守門可直接讀南區(206)與北區高階(207)
        mockMvc.perform(get("/api/vulnerable/scoped-accounts/206"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orgCode").value("SOUTH"));
        mockMvc.perform(get("/api/vulnerable/scoped-accounts/207"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authority").value("ROLE_ADMIN"));

        // 對照組：北區組長查北區交易員(204) → 200
        mockMvc.perform(get("/api/secure/scoped-accounts/204")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("north_trader"));

        // 查同組高階帳號(207) → 403 + 無權限存取此資料
        mockMvc.perform(get("/api/secure/scoped-accounts/207")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString(DENIED_MSG)))
                .andExpect(jsonPath("$.reason").value("OUT_OF_SCOPE"));

        // 查跨組南區帳號(206) → 403 + 無權限存取此資料
        mockMvc.perform(get("/api/secure/scoped-accounts/206")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString(DENIED_MSG)))
                .andExpect(jsonPath("$.reason").value("OUT_OF_SCOPE"));
    }

    @Test
    @DisplayName("SCOPE-004~007：指派高階角色、跨組改組織、巢狀／底線參數、多值與 MISMATCH／NO_ROOT 全數 403 攔截")
    void writeAttacks_allBlockedByInterceptor() throws Exception {
        // 1. 指派高階角色：Vulnerable 放行；Secure 403 ROLE_NOT_ASSIGNABLE
        mockMvc.perform(post("/api/vulnerable/scoped-accounts/assign-role")
                        .param("accountId", "999999999")
                        .param("role", "ROLE_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VULNERABLE_ROLE_ELEVATED"));

        mockMvc.perform(post("/api/secure/scoped-accounts/assign-role")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH")
                        .param("accountId", "999999999")
                        .param("role", "ROLE_ADMIN"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString(DENIED_MSG)))
                .andExpect(jsonPath("$.reason").value("ROLE_NOT_ASSIGNABLE"));

        // 2. 跨組改組織（account.org 與 account.org.id 兩種寫法都擋）
        mockMvc.perform(post("/api/secure/scoped-accounts/update")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH")
                        .param("account.id", "999999999")
                        .param("account.org", "30"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("ORG_NOT_ALLOWED"));

        mockMvc.perform(post("/api/secure/scoped-accounts/update")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH")
                        .param("account.id", "999999999")
                        .param("account.org.id", "30"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("ORG_NOT_ALLOWED"));

        // 3. 巢狀綁定與底線前綴：連 ADMIN 也擋 NESTED_BINDING
        mockMvc.perform(post("/api/secure/scoped-accounts/update")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "sys_admin")
                        .header("X-Demo-Role", "ROLE_ADMIN")
                        .param("account.id", "999999999")
                        .param("account.org.name", "TAMPERED"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("NESTED_BINDING"));

        mockMvc.perform(post("/api/secure/scoped-accounts/update")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "sys_admin")
                        .header("X-Demo-Role", "ROLE_ADMIN")
                        .param("account.id", "999999999")
                        .param("_account.org.isDel", "true"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("NESTED_BINDING"));

        // 4. 雙來源不一致 MISMATCH（拿北區 204 搭南區角色關聯 306）與孤兒 NO_ROOT（309）
        mockMvc.perform(post("/api/secure/scoped-accounts/assign-role")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH")
                        .param("accountId", "204")
                        .param("roleLinkId", "306")
                        .param("role", "ROLE_MEMBER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("MISMATCH"));

        mockMvc.perform(post("/api/secure/scoped-accounts/assign-role")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH")
                        .param("roleLinkId", "309")
                        .param("role", "ROLE_MEMBER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("NO_ROOT"));

        // 5. 多值參數汙染 MULTI_VALUE
        mockMvc.perform(post("/api/secure/scoped-accounts/update")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH")
                        .param("account.id", "204", "206"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("MULTI_VALUE"));

        // 6. 表單選項 API 與 Policy 一致
        mockMvc.perform(get("/api/secure/scoped-accounts/options")
                        .header("X-Demo-User", "north_lead")
                        .header("X-Demo-Role", "ROLE_TEAM_LEAD")
                        .header("X-Demo-Org", "NORTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.managerType").value("TEAM_LEAD"))
                .andExpect(jsonPath("$.assignableRoles", hasSize(1)))
                .andExpect(jsonPath("$.assignableRoles[0].authority").value("ROLE_MEMBER"))
                .andExpect(jsonPath("$.orgOptions", hasSize(1)))
                .andExpect(jsonPath("$.orgOptions[0].code").value("NORTH"));
    }
}
