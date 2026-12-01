package com.trading.sqli.ssrf;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】SSRF API：Vulnerable 任意 URL；Secure 白名單。
 */
@RestController
@RequestMapping("/api")
public class SsrfController {

    private final SsrfFetchService fetchService;

    public SsrfController(SsrfFetchService fetchService) {
        this.fetchService = fetchService;
    }

    @GetMapping("/vulnerable/fetch")
    public Map<String, Object> vulnerable(@RequestParam("url") String url) {
        try {
            return fetchService.fetchVulnerable(url);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, ex.getMessage());
        }
    }

    @GetMapping("/secure/fetch")
    public Map<String, Object> secure(@RequestParam("url") String url) {
        try {
            return fetchService.fetchSecure(url);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, ex.getMessage());
        }
    }
}
