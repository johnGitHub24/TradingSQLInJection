package com.trading.sqli.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 【職責】SQL Injection 整合測試：真 H2 + MockMvc 對照 Vulnerable／Secure。
 * <p>【技巧】{@code @Tag("integration")}；payload {@code admin' OR '1'='1}。
 * <p>【概念】SECURITY TEST：證明拼接可被利用、參數化不可被利用。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@DisplayName("SQL Injection 整合測試")
class SqlInjectionIntegrationTest {

    private static final String INJECTION = "admin' OR '1'='1";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("SQLI-001：正常 username=admin → Vulnerable／Secure 皆 1 筆")
    void normalLookup_returnsSingleUser_onBothApis() throws Exception {
        mockMvc.perform(get("/api/vulnerable/users").param("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("admin"));

        mockMvc.perform(get("/api/secure/users").param("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("admin"));
    }

    @Test
    @DisplayName("SQLI-002：注入 payload → Vulnerable 回多筆（漏洞可觸發）")
    void injection_onVulnerable_returnsMultipleUsers() throws Exception {
        mockMvc.perform(get("/api/vulnerable/users").param("username", INJECTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    @DisplayName("SQLI-003：同 payload → Secure 回空（修補有效）")
    void injection_onSecure_returnsEmpty() throws Exception {
        mockMvc.perform(get("/api/secure/users").param("username", INJECTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
