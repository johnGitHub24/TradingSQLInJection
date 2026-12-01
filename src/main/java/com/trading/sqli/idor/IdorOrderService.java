package com.trading.sqli.idor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * 【職責】訂單查詢（IDOR／BOLA Demo 資料存取）。
 * <p>【技巧】Vulnerable 只依 id；Secure 再驗 owner。
 * <p>【概念】Broken Object Level Authorization：知道 ID 就能讀他人資源。
 */
@Service
public class IdorOrderService {

    private final JdbcTemplate jdbc;

    public IdorOrderService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Map<String, Object>> findById(long id) {
        var list = jdbc.query(
                "SELECT id, owner_username, symbol, amount FROM demo_orders WHERE id = ?",
                (rs, rowNum) -> Map.<String, Object>of(
                        "id", rs.getLong("id"),
                        "ownerUsername", rs.getString("owner_username"),
                        "symbol", rs.getString("symbol"),
                        "amount", rs.getBigDecimal("amount")),
                id);
        return list.stream().findFirst();
    }

    public Optional<Map<String, Object>> findByIdForOwner(long id, String username) {
        return findById(id).filter(row -> username.equals(row.get("ownerUsername")));
    }
}
