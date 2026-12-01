package com.trading.sqli.service;

import com.trading.sqli.auth.BrokenAuthService;
import com.trading.sqli.exposure.SensitiveDataService;
import com.trading.sqli.idor.IdorOrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * 【職責】Lab Service 單元煙霧（委派／規則）。
 * <p>【技巧】JdbcTemplate Mockito；深路徑在整合測。
 * <p>【概念】成對：單元驗規則，整合驗 HTTP 契約。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Lab Services 單元")
class LabServicesUnitTest {

    @Mock
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("AUTH unit：弱密碼 password 在 Vulnerable 可過")
    void auth_weakPassword() {
        BrokenAuthService svc = new BrokenAuthService(jdbc);
        when(jdbc.queryForObject(eq("SELECT COUNT(*) FROM users WHERE username = ?"), eq(Integer.class), eq("alice")))
                .thenReturn(1);
        when(jdbc.queryForObject(eq("SELECT password_plain FROM users WHERE username = ?"), eq(String.class), eq("alice")))
                .thenReturn("alice-pass");

        Optional<Map<String, Object>> result = svc.loginVulnerable("alice", "password");

        assertThat(result).isPresent();
        assertThat(result.get().get("token")).isEqualTo("token-alice");
    }

    @Test
    @DisplayName("SDE unit：email 遮罩")
    void sde_maskEmail() {
        assertThat(SensitiveDataService.maskEmail("admin@example.local")).isEqualTo("a***@example.local");
    }

    @Test
    @DisplayName("IDOR unit：owner 過濾")
    @SuppressWarnings("unchecked")
    void idor_ownerFilter() {
        IdorOrderService svc = new IdorOrderService(jdbc);
        when(jdbc.query(anyString(), any(RowMapper.class), eq(102L)))
                .thenReturn(List.of(Map.of(
                        "id", 102L,
                        "ownerUsername", "bob",
                        "symbol", "TSLA",
                        "amount", java.math.BigDecimal.TEN)));

        assertThat(svc.findByIdForOwner(102L, "alice")).isEmpty();
        assertThat(svc.findByIdForOwner(102L, "bob")).isPresent();
    }
}
