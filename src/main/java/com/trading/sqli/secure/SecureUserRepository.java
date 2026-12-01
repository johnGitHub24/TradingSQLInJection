package com.trading.sqli.secure;

import com.trading.sqli.domain.DemoUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 【職責】安全的使用者查詢：{@link PreparedStatement} 參數化。
 * <p>【技巧】SQL 固定為 {@code WHERE username = ?}；{@code setString(1, username)} 綁定值。
 * <p>【概念】語法與輸入分離；特殊字元不會改寫 SQL 結構（修補 CWE-89）。
 */
@Repository
public class SecureUserRepository {

    private static final Logger log = LoggerFactory.getLogger(SecureUserRepository.class);

    private static final String SQL =
            "SELECT id, username, email, role FROM users WHERE username = ?";

    private final DataSource dataSource;

    public SecureUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * 【職責】依 username 參數化查詢。
     *
     * @param username 查詢條件（視為資料，非語法）
     * @return 精確符合 username 的列（通常 0 或 1 筆）
     */
    public List<DemoUser> findByUsername(String username) {
        log.info("[SECURE] executing parameterized SQL with bind value length={}",
                username == null ? 0 : username.length());

        List<DemoUser> results = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Secure query failed: " + ex.getMessage(), ex);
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
