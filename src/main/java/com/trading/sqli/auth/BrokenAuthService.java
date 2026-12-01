package com.trading.sqli.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 【職責】Broken Authentication Demo：弱密碼／可預測 Token vs 較強規則。
 * <p>【技巧】Vulnerable Token＝{@code token-<username>}；Secure＝隨機 UUID 存 Map。
 * <p>【概念】CWE-287／308：弱憑證與可預測 Session／Token。
 */
@Service
public class BrokenAuthService {

    private final JdbcTemplate jdbc;
    private final ConcurrentHashMap<String, String> secureSessions = new ConcurrentHashMap<>();

    public BrokenAuthService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Map<String, Object>> loginVulnerable(String username, String password) {
        // INTENTIONALLY WEAK: accepts password "password" for any known user OR real plain
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, username);
        if (count == null || count == 0) {
            return Optional.empty();
        }
        String plain = jdbc.queryForObject(
                "SELECT password_plain FROM users WHERE username = ?", String.class, username);
        if ("password".equals(password) || password.equals(plain)) {
            return Optional.of(Map.of(
                    "username", username,
                    "token", "token-" + username,
                    "weak", true));
        }
        return Optional.empty();
    }

    public Optional<Map<String, Object>> loginSecure(String username, String password) {
        var rows = jdbc.query(
                "SELECT username, password_plain FROM users WHERE username = ?",
                (rs, i) -> Map.of(
                        "username", rs.getString("username"),
                        "password_plain", rs.getString("password_plain")),
                username);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        String plain = String.valueOf(rows.getFirst().get("password_plain"));
        // Demo「較強」：拒絕通用弱密碼 password；必須精確符合種子密碼
        if ("password".equals(password) || !plain.equals(password)) {
            return Optional.empty();
        }
        if (password.length() < 8) {
            return Optional.empty();
        }
        String token = UUID.randomUUID().toString();
        secureSessions.put(token, username);
        return Optional.of(Map.of(
                "username", username,
                "token", token,
                "weak", false));
    }

    public Optional<String> resolveSecureUser(String token) {
        return Optional.ofNullable(secureSessions.get(token));
    }
}
