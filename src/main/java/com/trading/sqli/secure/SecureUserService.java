package com.trading.sqli.secure;

import com.trading.sqli.domain.DemoUser;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 【職責】Secure 路徑的應用服務：委派參數化查詢。
 * <p>【技巧】與 Vulnerable Service 相同契約，便於對照測試。
 * <p>【概念】修補點在 Repository 層；Service 仍負責業務邊界。
 */
@Service
public class SecureUserService {

    private final SecureUserRepository repository;

    public SecureUserService(SecureUserRepository repository) {
        this.repository = repository;
    }

    /**
     * 【職責】依 username 查詢（參數化實作）。
     *
     * @param username 查詢條件
     * @return 查詢結果列
     */
    public List<DemoUser> findByUsername(String username) {
        return repository.findByUsername(username);
    }
}
