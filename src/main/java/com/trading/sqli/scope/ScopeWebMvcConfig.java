package com.trading.sqli.scope;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 【職責】將 {@link ScopeAccessInterceptor} 掛載到 Secure 跨組別帳號管理路徑。
 * <p>【技巧】Vulnerable 路徑刻意不掛載，保留對照演示；實際是否攔截仍由
 * {@link RecordScopeConfig#COVERED_CONTROLLERS} 白名單控制。
 * <p>【概念】對照 Grails {@code AccountAccessInterceptor} 的 {@code match(controller: ...)}。
 */
@Configuration
public class ScopeWebMvcConfig implements WebMvcConfigurer {

    private final ScopeAccessInterceptor scopeAccessInterceptor;

    public ScopeWebMvcConfig(ScopeAccessInterceptor scopeAccessInterceptor) {
        this.scopeAccessInterceptor = scopeAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(scopeAccessInterceptor)
                .addPathPatterns("/api/secure/scoped-accounts/**", "/api/secure/draft-preview/**");
    }
}
