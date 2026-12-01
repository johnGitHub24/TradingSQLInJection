package com.trading.sqli.secure;

import com.trading.sqli.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 【職責】暴露安全查詢 API：{@code GET /api/secure/users}。
 * <p>【技巧】同一 query 參數契約；底層改用 PreparedStatement。
 * <p>【概念】修補後同 payload 無法改變 SQL 語意。
 */
@RestController
@RequestMapping("/api/secure/users")
@Tag(name = "Secure — Parameterized Query", description = "修補後：PreparedStatement 參數化")
public class SecureUserController {

    private final SecureUserService userService;

    public SecureUserController(SecureUserService userService) {
        this.userService = userService;
    }

    /**
     * 【職責】依 username 查使用者（Secure）。
     *
     * @param username 使用者名稱（以參數綁定）
     * @return 精確符合的使用者列表
     */
    @GetMapping
    @Operation(summary = "查詢使用者（Secure）",
            description = "PreparedStatement；注入字串只當字面值比對")
    public List<UserResponse> findByUsername(@RequestParam("username") String username) {
        return userService.findByUsername(username).stream().map(UserResponse::from).toList();
    }
}
