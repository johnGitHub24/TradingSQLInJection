package com.trading.sqli.exposure;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】Sensitive Data Exposure API。
 */
@RestController
@RequestMapping("/api")
public class SensitiveDataController {

    private final SensitiveDataService dataService;

    public SensitiveDataController(SensitiveDataService dataService) {
        this.dataService = dataService;
    }

    @GetMapping("/vulnerable/profile")
    public Map<String, Object> vulnerable(@RequestParam("username") String username) {
        try {
            return dataService.profileVulnerable(username);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/secure/profile")
    public Map<String, Object> secure(@RequestParam("username") String username) {
        try {
            return dataService.profileSecure(username);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
