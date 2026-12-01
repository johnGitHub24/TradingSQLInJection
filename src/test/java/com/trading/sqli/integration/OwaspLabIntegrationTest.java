package com.trading.sqli.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 【職責】其餘 OWASP Demo 整合成對（XSS～Sensitive Data）。
 * <p>【技巧】{@code RANDOM_PORT} 供 SSRF 自打本機 health。
 * <p>【概念】每個議題：Vulnerable 可觸發／Secure 擋住。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("integration")
@DisplayName("OWASP Lab 整合測試")
class OwaspLabIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("XSS-001／002：反射腳本 Vulnerable 原樣；Secure 編碼")
    void xss_reflected() throws Exception {
        String payload = "<script>alert(1)</script>";
        mockMvc.perform(get("/api/vulnerable/xss").param("q", payload))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(containsString("<script>alert(1)</script>")));

        mockMvc.perform(get("/api/secure/xss").param("q", payload))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(containsString("&lt;script&gt;")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(not(containsString("<script>alert(1)</script>"))));
    }

    @Test
    @DisplayName("CSRF-001／002：無 Token 可轉；有 Token 才過 Secure")
    void csrf_transfer() throws Exception {
        String body = "{\"to\":\"bob\",\"amount\":1}";
        mockMvc.perform(post("/api/vulnerable/transfer")
                        .header("X-Demo-User", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.csrfProtected").value(false));

        mockMvc.perform(post("/api/secure/transfer")
                        .header("X-Demo-User", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        MvcResult tokenRes = mockMvc.perform(get("/api/secure/csrf-token").header("X-Demo-User", "alice"))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(tokenRes.getResponse().getContentAsString()).get("csrfToken").asText();

        mockMvc.perform(post("/api/secure/transfer")
                        .header("X-Demo-User", "alice")
                        .header("X-CSRF-TOKEN", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.csrfProtected").value(true));
    }

    @Test
    @DisplayName("IDOR-001／002：alice 讀 bob 單 Vulnerable 成功；Secure 404")
    void idor_order() throws Exception {
        mockMvc.perform(get("/api/vulnerable/orders/102"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerUsername").value("bob"));

        mockMvc.perform(get("/api/secure/orders/102").header("X-Demo-User", "alice"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/secure/orders/101").header("X-Demo-User", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerUsername").value("alice"));
    }

    @Test
    @DisplayName("AUTH-001／002：弱密碼 password 僅 Vulnerable 接受")
    void broken_auth() throws Exception {
        mockMvc.perform(post("/api/vulnerable/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-alice"))
                .andExpect(jsonPath("$.weak").value(true));

        mockMvc.perform(post("/api/secure/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"password\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/secure/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"password\":\"alice-pass\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weak").value(false));
    }

    @Test
    @DisplayName("BAC-001／002：無角色可讀 secrets；Secure 需 ADMIN")
    void broken_access() throws Exception {
        mockMvc.perform(get("/api/vulnerable/admin/secrets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vault").exists());

        mockMvc.perform(get("/api/secure/admin/secrets").header("X-Demo-Role", "USER"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/secure/admin/secrets").header("X-Demo-Role", "ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("SSRF-001／002：Secure 拒非白名單；允許本機靶埠 /ok")
    void ssrf_fetch() throws Exception {
        mockMvc.perform(get("/api/secure/fetch").param("url", "http://example.com/"))
                .andExpect(status().isBadRequest());

        MvcResult targetRes = mockMvc.perform(get("/api/demo/ssrf-target"))
                .andExpect(status().isOk())
                .andReturn();
        String target = objectMapper.readTree(targetRes.getResponse().getContentAsString()).get("url").asText();

        MvcResult ok = mockMvc.perform(get("/api/secure/fetch").param("url", target))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(ok.getResponse().getContentAsString());
        assertThat(node.get("secureMode").asBoolean()).isTrue();
        assertThat(node.get("status").asInt()).isEqualTo(200);

        mockMvc.perform(get("/api/vulnerable/fetch").param("url", target))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.secureMode").value(false));
    }

    @Test
    @DisplayName("PATH-001／002：../ 可讀外檔；Secure 拒絕")
    void path_traversal() throws Exception {
        mockMvc.perform(get("/api/vulnerable/files").param("name", "../secret-outside.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("TOP-SECRET-DEMO"));

        mockMvc.perform(get("/api/secure/files").param("name", "../secret-outside.txt"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/secure/files").param("name", "public.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("hello-public"));
    }

    @Test
    @DisplayName("CMD-001／002：shell 串接注入；Secure 白名單拒絕")
    void command_injection() throws Exception {
        MvcResult vuln = mockMvc.perform(get("/api/vulnerable/echo").param("text", "hi & echo PWNED"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(vuln.getResponse().getContentAsString()).contains("PWNED");

        mockMvc.perform(get("/api/secure/echo").param("text", "hi & echo PWNED"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/secure/echo").param("text", "hello"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.secureMode").value(true));
    }

    @Test
    @DisplayName("SDE-001／002：Vulnerable 回明文密碼；Secure 遮罩")
    void sensitive_data() throws Exception {
        mockMvc.perform(get("/api/vulnerable/profile").param("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").value("admin123"));

        mockMvc.perform(get("/api/secure/profile").param("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").value("***"))
                .andExpect(jsonPath("$.email").value("a***@example.local"));
    }
}
