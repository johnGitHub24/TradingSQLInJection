package com.trading.sqli.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】Broken Authentication API。
 * <p>【技巧】POST JSON {@code username}/{@code password}。
 * <p>【概念】對照弱密碼接受與可預測 Token。
 */
@RestController
@RequestMapping("/api")
public class BrokenAuthController {

    public record LoginRequest(String username, String password) {
    }

    private final BrokenAuthService authService;

    public BrokenAuthController(BrokenAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/vulnerable/login")
    public Map<String, Object> vulnerable(@RequestBody LoginRequest req) {
        return authService.loginVulnerable(req.username(), req.password())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @PostMapping("/secure/login")
    public Map<String, Object> secure(@RequestBody LoginRequest req) {
        return authService.loginSecure(req.username(), req.password())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
