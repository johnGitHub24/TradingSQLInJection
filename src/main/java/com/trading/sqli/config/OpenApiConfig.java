package com.trading.sqli.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 【職責】springdoc OpenAPI 基本資訊。
 * <p>【技巧】標明本倉為隔離練習 Lab。
 * <p>【概念】Swagger 方便手動對照 Vulnerable／Secure 兩條路徑。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tradingSqlInjectionOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TradingSQLInJection — OWASP (Open Worldwide Application Security Project) Lab")
                .description("本機隔離 Demo：Vulnerable（字串拼接）vs Secure（PreparedStatement）。禁止公開部署。")
                .version("0.1.0-SNAPSHOT"));
    }
}
