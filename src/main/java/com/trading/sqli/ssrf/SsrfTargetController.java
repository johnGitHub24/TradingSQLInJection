package com.trading.sqli.ssrf;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 【職責】回傳本機 SSRF 靶 URL，供 Smoke／手冊查詢動態埠。
 */
@RestController
@RequestMapping("/api/demo")
public class SsrfTargetController {

    private final DemoSsrfTargetServer targetServer;

    public SsrfTargetController(DemoSsrfTargetServer targetServer) {
        this.targetServer = targetServer;
    }

    @GetMapping("/ssrf-target")
    public Map<String, Object> target() {
        return Map.of(
                "url", targetServer.getOkUrl(),
                "port", targetServer.getPort(),
                "path", "/ok");
    }
}
