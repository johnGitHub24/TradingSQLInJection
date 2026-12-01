package com.trading.sqli.service;

import com.trading.sqli.domain.DemoUser;
import com.trading.sqli.vulnerable.VulnerableUserRepository;
import com.trading.sqli.vulnerable.VulnerableUserService;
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
 * 【職責】VulnerableUserService 單元測試（委派 Repository）。
 * <p>【技巧】Mockito；真實注入行為在整合測 SQLI-002。
 * <p>【概念】成對：單元驗委派；整合驗字串拼接可被改寫。
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("VulnerableUserService 單元")
class VulnerableUserServiceTest {

    @Mock
    private VulnerableUserRepository repository;

    @InjectMocks
    private VulnerableUserService service;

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
    @DisplayName("SQLI-002 unit：注入字串同樣委派（不在單元層擋）")
    void findByUsername_injectionPayload_stillDelegates() {
        String payload = "admin' OR '1'='1";
        when(repository.findByUsername(payload)).thenReturn(List.of(
                new DemoUser(1L, "admin", "admin@example.local", "ADMIN"),
                new DemoUser(2L, "alice", "alice@example.local", "USER")));

        List<DemoUser> result = service.findByUsername(payload);

        assertThat(result).hasSize(2);
        verify(repository).findByUsername(payload);
    }
}
