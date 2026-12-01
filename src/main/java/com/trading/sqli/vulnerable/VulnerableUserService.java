package com.trading.sqli.vulnerable;

import com.trading.sqli.domain.DemoUser;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 【職責】Vulnerable 路徑的應用服務：委派字串拼接查詢。
 * <p>【技巧】Controller 不直呼 Repository；業務邊界留在 Service。
 * <p>【概念】對照 Secure 路徑，凸顯同一契約、不同資料存取寫法。
 */
@Service
public class VulnerableUserService {

    private final VulnerableUserRepository repository;

    public VulnerableUserService(VulnerableUserRepository repository) {
        this.repository = repository;
    }

    /**
     * 【職責】依 username 查詢（脆弱實作）。
     *
     * @param username 查詢條件
     * @return 查詢結果列
     */
    public List<DemoUser> findByUsername(String username) {
        return repository.findByUsername(username);
    }
}
