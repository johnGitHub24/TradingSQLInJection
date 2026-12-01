package com.trading.sqli.csrf;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 【職責】Demo 轉帳與 CSRF Token 發行／驗證。
 * <p>【技巧】Token 存記憶體 Map（本機 Demo）；Secure 路徑才驗 Token。
 * <p>【概念】CSRF：瀏覽器自動帶 Cookie／Session 時，缺 Token 可被跨站觸發狀態變更。
 */
@Service
public class CsrfTransferService {

    private final JdbcTemplate jdbc;
    private final ConcurrentHashMap<String, String> tokensByUser = new ConcurrentHashMap<>();

    public CsrfTransferService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String issueToken(String username) {
        String token = UUID.randomUUID().toString();
        tokensByUser.put(username, token);
        return token;
    }

    public boolean validateToken(String username, String token) {
        if (username == null || token == null) {
            return false;
        }
        return token.equals(tokensByUser.get(username));
    }

    @Transactional
    public BigDecimal transfer(String fromUser, String toUser, BigDecimal amount) {
        BigDecimal fromBal = jdbc.queryForObject(
                "SELECT balance FROM demo_balances WHERE username = ?", BigDecimal.class, fromUser);
        BigDecimal toBal = jdbc.queryForObject(
                "SELECT balance FROM demo_balances WHERE username = ?", BigDecimal.class, toUser);
        if (fromBal == null || toBal == null) {
            throw new IllegalArgumentException("unknown user");
        }
        if (fromBal.compareTo(amount) < 0) {
            throw new IllegalArgumentException("insufficient");
        }
        jdbc.update("UPDATE demo_balances SET balance = ? WHERE username = ?",
                fromBal.subtract(amount), fromUser);
        jdbc.update("UPDATE demo_balances SET balance = ? WHERE username = ?",
                toBal.add(amount), toUser);
        return jdbc.queryForObject(
                "SELECT balance FROM demo_balances WHERE username = ?", BigDecimal.class, fromUser);
    }

    public BigDecimal balanceOf(String username) {
        return jdbc.queryForObject(
                "SELECT balance FROM demo_balances WHERE username = ?", BigDecimal.class, username);
    }

    public Map<String, Object> snapshot(String username) {
        return Map.of("username", username, "balance", balanceOf(username));
    }
}
