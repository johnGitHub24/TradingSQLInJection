package com.trading.sqli.exposure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 【職責】Sensitive Data Exposure Demo：回應／日誌外洩 vs 遮罩。
 * <p>【技巧】Vulnerable 回 {@code password_plain}；Secure 遮罩密碼與 email。
 * <p>【概念】CWE-200／532：敏感欄位不應進 API／Log。
 */
@Service
public class SensitiveDataService {

    private static final Logger log = LoggerFactory.getLogger(SensitiveDataService.class);

    private final JdbcTemplate jdbc;

    public SensitiveDataService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Object> profileVulnerable(String username) {
        var row = load(username);
        // INTENTIONALLY VULNERABLE
        log.warn("[VULNERABLE-LOG] login dump username={} password={}", username, row.get("passwordPlain"));
        return Map.of(
                "username", row.get("username"),
                "email", row.get("email"),
                "password", row.get("passwordPlain"),
                "role", row.get("role"));
    }

    public Map<String, Object> profileSecure(String username) {
        var row = load(username);
        String email = String.valueOf(row.get("email"));
        String maskedEmail = maskEmail(email);
        log.info("[SECURE-LOG] profile read username={}", username);
        return Map.of(
                "username", row.get("username"),
                "email", maskedEmail,
                "password", "***",
                "role", row.get("role"));
    }

    private Map<String, Object> load(String username) {
        var list = jdbc.query(
                "SELECT username, email, role, password_plain FROM users WHERE username = ?",
                (rs, i) -> Map.<String, Object>of(
                        "username", rs.getString("username"),
                        "email", rs.getString("email"),
                        "role", rs.getString("role"),
                        "passwordPlain", rs.getString("password_plain")),
                username);
        if (list.isEmpty()) {
            throw new IllegalArgumentException("user not found");
        }
        return list.getFirst();
    }

    public static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
