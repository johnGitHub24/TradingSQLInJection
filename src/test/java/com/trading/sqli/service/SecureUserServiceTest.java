package com.trading.sqli.service;

import com.trading.sqli.domain.DemoUser;
import com.trading.sqli.secure.SecureUserRepository;
import com.trading.sqli.secure.SecureUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 【職責】SecureUserService 單元測試（委派參數化 Repository）。
 * <p>【技巧】Mockito；修補有效性在整合測 SQLI-003。
 * <p>【概念】與 Vulnerable 成對：同契約、不同實作。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SecureUserService 單元")
class SecureUserServiceTest {

    @Mock
    private SecureUserRepository repository;

    @InjectMocks
    private SecureUserService service;

    @Test
    @DisplayName("SQLI-001 unit：正常 username 委派 Repository")
    void findByUsername_delegates() {
        DemoUser admin = new DemoUser(1L, "admin", "admin@example.local", "ADMIN");
        when(repository.findByUsername("admin")).thenReturn(List.of(admin));

        List<DemoUser> result = service.findByUsername("admin");

        assertThat(result).containsExactly(admin);
        verify(repository).findByUsername("admin");
    }

    @Test
    @DisplayName("SQLI-003 unit：注入字串委派後預期空結果（修補契約）")
    void findByUsername_injectionPayload_emptyWhenSecure() {
        String payload = "admin' OR '1'='1";
        when(repository.findByUsername(payload)).thenReturn(List.of());

        List<DemoUser> result = service.findByUsername(payload);

        assertThat(result).isEmpty();
        verify(repository).findByUsername(payload);
    }
}
