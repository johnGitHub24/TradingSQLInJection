package com.trading.sqli;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 【職責】Spring 上下文載入煙霧測試。
 * <p>【技巧】{@code @Tag("integration")}；test profile 關閉啟動橫幅。
 * <p>【概念】確認 schema／data 與 Bean 可啟動。
 */
@SpringBootTest
@ActiveProfiles("test")
@Tag("integration")
@DisplayName("Application context")
class TradingSqlInjectionApplicationTests {

    @Test
    @DisplayName("contextLoads")
    void contextLoads() {
        // Spring context 成功啟動即通過
    }
}
