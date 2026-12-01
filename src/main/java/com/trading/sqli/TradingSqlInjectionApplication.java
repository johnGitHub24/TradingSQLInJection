package com.trading.sqli;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 【職責】OWASP SQL Injection Demo Lab 啟動入口。
 * <p>【技巧】以 Gradle {@code bootRun} 啟動（勿對本類綠箭頭）；埠見 {@code server.port}=8100。
 * <p>【概念】刻意保留 Vulnerable API 供本機隔離練習；正式環境禁止部署。
 */
@SpringBootApplication
public class TradingSqlInjectionApplication {

    public static void main(String[] args) {
        SpringApplication.run(TradingSqlInjectionApplication.class, args);
    }
}
