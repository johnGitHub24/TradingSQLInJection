package com.trading.sqli.csrf;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 【職責】CSRF Demo：Vulnerable 轉帳無 Token；Secure 需 {@code X-CSRF-TOKEN}。
 * <p>【技巧】以 {@code X-Demo-User} 模擬登入身分（本 Lab 無 Cookie Session）。
 * <p>【概念】狀態變更 API 必須有反 CSRF 機制（Token／SameSite 等）。
 */
@RestController
@RequestMapping("/api")
public class CsrfController {

    public record TransferRequest(String to, BigDecimal amount) {
    }

    private final CsrfTransferService transferService;

    public CsrfController(CsrfTransferService transferService) {
        this.transferService = transferService;
    }

    @GetMapping("/secure/csrf-token")
    public Map<String, String> issueToken(@RequestHeader("X-Demo-User") String user) {
        return Map.of("csrfToken", transferService.issueToken(user));
    }

    /** Vulnerable：無 CSRF Token 即可轉帳。 */
    @PostMapping("/vulnerable/transfer")
    public Map<String, Object> vulnerableTransfer(
            @RequestHeader("X-Demo-User") String user,
            @RequestBody TransferRequest body) {
        BigDecimal bal = transferService.transfer(user, body.to(), body.amount());
        return Map.of("ok", true, "from", user, "balance", bal, "csrfProtected", false);
    }

    /** Secure：必須帶有效 CSRF Token。 */
    @PostMapping("/secure/transfer")
    public Map<String, Object> secureTransfer(
            @RequestHeader("X-Demo-User") String user,
            @RequestHeader(value = "X-CSRF-TOKEN", required = false) String csrf,
            @RequestBody TransferRequest body) {
        if (!transferService.validateToken(user, csrf)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "CSRF token invalid");
        }
        BigDecimal bal = transferService.transfer(user, body.to(), body.amount());
        return Map.of("ok", true, "from", user, "balance", bal, "csrfProtected", true);
    }

    @GetMapping("/secure/balance")
    public Map<String, Object> balance(@RequestHeader("X-Demo-User") String user) {
        return transferService.snapshot(user);
    }
}
