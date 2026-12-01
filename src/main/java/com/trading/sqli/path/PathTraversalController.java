package com.trading.sqli.path;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】Path Traversal API。
 */
@RestController
@RequestMapping("/api")
public class PathTraversalController {

    private final PathTraversalService pathService;

    public PathTraversalController(PathTraversalService pathService) {
        this.pathService = pathService;
    }

    @GetMapping("/vulnerable/files")
    public Map<String, Object> vulnerable(@RequestParam("name") String name) {
        try {
            return pathService.readVulnerable(name);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @GetMapping("/secure/files")
    public Map<String, Object> secure(@RequestParam("name") String name) {
        try {
            return pathService.readSecure(name);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }
}
