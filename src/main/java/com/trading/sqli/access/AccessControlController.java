package com.trading.sqli.access;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】Broken Access Control Demo：管理端點有無角色檢查。
 * <p>【技巧】{@code X-Demo-Role}＝ADMIN／USER。
 * <p>【概念】功能層授權：非管理員不可讀 secrets。
 */
@RestController
@RequestMapping("/api")
public class AccessControlController {

    /** LAB-FIXTURE（C 級）：刻意可被越權讀取的虛構祕密，非真實機密。 */
    private static final Map<String, Object> SECRETS = Map.of(
            "vault", "demo-only-secret",
            "note", "fictional");

    @GetMapping("/vulnerable/admin/secrets")
    public Map<String, Object> vulnerable() {
        // INTENTIONALLY VULNERABLE — no role check
        return SECRETS;
    }

    @GetMapping("/secure/admin/secrets")
    public Map<String, Object> secure(@RequestHeader(value = "X-Demo-Role", required = false) String role) {
        if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ADMIN required");
        }
        return SECRETS;
    }
}
