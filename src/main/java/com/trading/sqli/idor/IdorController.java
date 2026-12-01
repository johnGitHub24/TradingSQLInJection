package com.trading.sqli.idor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】IDOR／BOLA Demo：Vulnerable 任意 id；Secure 驗資源歸屬。
 * <p>【技巧】{@code X-Demo-User} 模擬呼叫者。
 * <p>【概念】認證 ≠ 物件層授權。
 */
@RestController
@RequestMapping("/api")
public class IdorController {

    private final IdorOrderService orderService;

    public IdorController(IdorOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/vulnerable/orders/{id}")
    public Map<String, Object> vulnerable(@PathVariable long id) {
        return orderService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/secure/orders/{id}")
    public Map<String, Object> secure(
            @PathVariable long id,
            @RequestHeader("X-Demo-User") String user) {
        return orderService.findByIdForOwner(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
