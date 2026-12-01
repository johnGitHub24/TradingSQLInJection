package com.trading.sqli.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * 【職責】驗證啟動橫幅：關閉不印；開啟時印 health／框線。
 * <p>【技巧】Mockito Environment；stdout 以 UTF-8 捕捉。
 * <p>【概念】單元測不依賴已啟動的埠。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("StartupInfoLogger 單元測試")
class StartupInfoLoggerTest {

    @Mock
    private ApplicationReadyEvent event;

    @Mock
    private ConfigurableApplicationContext applicationContext;

    @Mock
    private ConfigurableEnvironment env;

    private final StartupInfoLogger logger = new StartupInfoLogger();

    @Test
    @DisplayName("enabled=false → 不印")
    void disabled_printsNothing() {
        when(event.getApplicationContext()).thenReturn(applicationContext);
        when(applicationContext.getEnvironment()).thenReturn(env);
        when(env.getProperty("startup.info.enabled", Boolean.class, true)).thenReturn(false);

        String out = captureStdout(() -> logger.onApplicationEvent(event));

        assertThat(out).doesNotContain("後端已啟動");
    }

    @Test
    @DisplayName("enabled + probe=false → 印 health／框線")
    void enabled_printsBannerWithoutProbe() {
        when(event.getApplicationContext()).thenReturn(applicationContext);
        when(applicationContext.getEnvironment()).thenReturn(env);
        when(env.getProperty("startup.info.enabled", Boolean.class, true)).thenReturn(true);
        when(env.getProperty("startup.info.project-name", "TradingSQLInJection")).thenReturn("TradingSQLInJection");
        when(env.getProperty("server.port", "8100")).thenReturn("8100");
        when(env.getProperty("startup.info.frontend", "none")).thenReturn("static");
        when(env.getProperty("startup.info.h2", Boolean.class, true)).thenReturn(true);
        when(env.getProperty("startup.info.api-docs", Boolean.class, true)).thenReturn(true);
        when(env.getProperty("startup.info.probe", Boolean.class, true)).thenReturn(false);
        when(env.getProperty("startup.info.home-path", "/")).thenReturn("/");
        when(env.getProperty("startup.info.extra-paths")).thenReturn("/swagger-ui.html");
        when(env.getProperty("spring.datasource.url", "jdbc:h2:mem:sqli")).thenReturn("jdbc:h2:mem:sqli");

        String out = captureStdout(() -> logger.onApplicationEvent(event));

        assertThat(out).contains("後端已啟動");
        assertThat(out).contains("/actuator/health");
        assertThat(out).contains("Vulnerable API");
        assertThat(out).doesNotContain("[UP]");
    }

    private static String captureStdout(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream capture = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
