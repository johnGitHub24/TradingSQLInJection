package com.trading.sqli.dto;

import com.trading.sqli.domain.DemoUser;

/**
 * 【職責】使用者查詢 API 回應 DTO。
 * <p>【技巧】Java record；由 {@link DemoUser} 轉換。
 * <p>【概念】Request／Response 分離；本 Lab 僅有查詢，無寫入 Request。
 */
public record UserResponse(long id, String username, String email, String role) {

    public static UserResponse from(DemoUser user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
