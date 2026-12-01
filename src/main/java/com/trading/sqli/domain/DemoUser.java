package com.trading.sqli.domain;

/**
 * 【職責】Demo 使用者列（對應 {@code users} 表）。
 * <p>【技巧】不可變值物件；由 JDBC ResultSet 組裝，非 JPA Entity。
 * <p>【概念】本 Lab 刻意用 JDBC 示範 SQL 拼接 vs 參數化，故不用 Entity。
 */
public final class DemoUser {

    private final long id;
    private final String username;
    private final String email;
    private final String role;

    public DemoUser(long id, String username, String email, String role) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }
}
