package com.trading.sqli.vulnerable;

import com.trading.sqli.domain.DemoUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 【職責】刻意脆弱的使用者查詢：以字串拼接組 SQL（教學用）。
 * <p>【技巧】{@link Statement#executeQuery(String)} + {@code "'" + username + "'"}；
 * <br>輸入可改寫 WHERE 語意（例如 {@code admin' OR '1'='1}）。
 * <p>【概念】SQL Injection（CWE-89）：語法與資料未分離。
 * <p>【邊界】僅本機 Demo；正式程式禁止此寫法（見 {@code secure} 套件）。
 */
@Repository
public class VulnerableUserRepository {

    private static final Logger log = LoggerFactory.getLogger(VulnerableUserRepository.class);

    private final DataSource dataSource;

    public VulnerableUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * 【職責】依 username 查使用者；輸入直接拼進 SQL。
     * <p>【技巧】先記錄組好的 SQL，方便分析攻擊字串如何改語意。
     *
     * @param username 查詢條件（不可信任）
     * @return 符合條件的列（注入成功時可能回傳多筆）
     */
    public List<DemoUser> findByUsername(String username) {
        // INTENTIONALLY VULNERABLE — 字串拼接（勿用於正式環境）
        String sql = "SELECT id, username, email, role FROM users WHERE username = '" + username + "'";
        log.warn("[VULNERABLE] executing concatenated SQL: {}", sql);

        List<DemoUser> results = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Vulnerable query failed: " + ex.getMessage(), ex);
        }
        return results;
    }

    private static DemoUser mapRow(ResultSet rs) throws SQLException {
        return new DemoUser(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("role"));
    }
}
