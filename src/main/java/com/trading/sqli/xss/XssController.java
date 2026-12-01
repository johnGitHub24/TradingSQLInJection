package com.trading.sqli.xss;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * 【職責】Reflected XSS Demo：Vulnerable 直接回拼 HTML；Secure 輸出編碼。
 * <p>【技巧】{@code produces = TEXT_HTML_VALUE} 方便瀏覽器／測試觀察。
 * <p>【概念】CWE-79：不可信輸入寫入 HTML 未編碼即可執行腳本。
 */
@RestController
@RequestMapping("/api")
public class XssController {

    /**
     * 【職責】Vulnerable：反射未編碼的 {@code q}。
     */
    @GetMapping(value = "/vulnerable/xss", produces = MediaType.TEXT_HTML_VALUE)
    public String vulnerable(@RequestParam("q") String q) {
        // INTENTIONALLY VULNERABLE
        return "<html><body><h1>Search</h1><p>You searched: " + q + "</p></body></html>";
    }

    /**
     * 【職責】Secure：{@link HtmlUtils#htmlEscape(String)} 後再輸出。
     */
    @GetMapping(value = "/secure/xss", produces = MediaType.TEXT_HTML_VALUE)
    public String secure(@RequestParam("q") String q) {
        String safe = HtmlUtils.htmlEscape(q == null ? "" : q);
        return "<html><body><h1>Search</h1><p>You searched: " + safe + "</p></body></html>";
    }
}
