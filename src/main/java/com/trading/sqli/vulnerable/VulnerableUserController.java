package com.trading.sqli.vulnerable;

import com.trading.sqli.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 【職責】暴露刻意脆弱的查詢 API：{@code GET /api/vulnerable/users}。
 * <p>【技巧】query 參數 {@code username} 未經淨化即進 SQL 拼接。
 * <p>【概念】練習「攻擊面」：僅改 query 即可改變 SQL 語意。
 * <p>【邊界】本機隔離 Demo；禁止公開部署。
 */
@RestController
@RequestMapping("/api/vulnerable/users")
@Tag(name = "Vulnerable — SQL Injection", description = "刻意脆弱：字串拼接 SQL（僅本機練習）")
public class VulnerableUserController {

    private final VulnerableUserService userService;

    public VulnerableUserController(VulnerableUserService userService) {
        this.userService = userService;
    }

    /**
     * 【職責】依 username 查使用者（Vulnerable）。
     *
     * @param username 使用者名稱（可被注入）
     * @return 符合條件的使用者列表
     */
    @GetMapping
    @Operation(summary = "查詢使用者（Vulnerable）",
            description = "輸入直接拼進 SQL。試：username=admin' OR '1'='1")
    public List<UserResponse> findByUsername(@RequestParam("username") String username) {
        return userService.findByUsername(username).stream().map(UserResponse::from).toList();
    }
}
