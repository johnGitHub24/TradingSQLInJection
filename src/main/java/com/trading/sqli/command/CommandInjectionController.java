package com.trading.sqli.command;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/**
 * 【職責】Command Injection API（僅本機；輸入進 shell）。
 */
@RestController
@RequestMapping("/api")
public class CommandInjectionController {

    private final CommandInjectionService commandService;

    public CommandInjectionController(CommandInjectionService commandService) {
        this.commandService = commandService;
    }

    @GetMapping("/vulnerable/echo")
    public Map<String, Object> vulnerable(@RequestParam("text") String text) {
        try {
            return commandService.echoVulnerable(text);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @GetMapping("/secure/echo")
    public Map<String, Object> secure(@RequestParam("text") String text) {
        try {
            return commandService.echoSecure(text);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }
}
