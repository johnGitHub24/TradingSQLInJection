package com.trading.sqli.scope;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 【職責】SCOPE-002：正式攔截器白名單上線開關與結構契約測試（對照實務 {@code RecordAccessInterceptorSpec}）。
 * <p>【技巧】不啟動 Web 容器；直接驗證 {@link RecordScopeConfig#CONTROLLERS}、{@link RecordScopeConfig#COVERED_CONTROLLERS}
 * 與攔截器／決策器方法簽章。
 * <p>【概念】區分「已註冊規則」與「已驗收放進白名單上線」：{@code draftPreview}（對照 {@code sw200}）
 * 必須不在 {@code COVERED_CONTROLLERS} 中，直到驗收完成才逐支打開。
 */
@DisplayName("RecordScopeConfig 白名單契約測試 (SCOPE-002)")
class RecordScopeConfigContractTest {

    @Test
    @DisplayName("已註冊清單與白名單上線開關契約（未驗收模組不可進 COVERED）")
    void coveredControllers_whitelistContract() {
        assertThat(RecordScopeConfig.CONTROLLERS.keySet())
                .contains(
                        RecordScopeConfig.CTRL_SCOPED_ACCOUNTS,
                        RecordScopeConfig.CTRL_ORDERS_SCOPE,
                        RecordScopeConfig.CTRL_DRAFT_PREVIEW);

        assertThat(RecordScopeConfig.COVERED_CONTROLLERS)
                .contains(RecordScopeConfig.CTRL_SCOPED_ACCOUNTS)
                .doesNotContain(RecordScopeConfig.CTRL_DRAFT_PREVIEW);

        assertThat(RecordScopeConfig.isCovered(RecordScopeConfig.CTRL_SCOPED_ACCOUNTS)).isTrue();
        assertThat(RecordScopeConfig.isCovered(RecordScopeConfig.CTRL_DRAFT_PREVIEW)).isFalse();
        assertThat(RecordScopeConfig.resolveControllerKey("/api/secure/scoped-accounts/204"))
                .isEqualTo(RecordScopeConfig.CTRL_SCOPED_ACCOUNTS);
        assertThat(RecordScopeConfig.resolveControllerKey("/api/vulnerable/scoped-accounts/204"))
                .isNull();
    }

    @Test
    @DisplayName("結構契約：攔截器有 preHandle 且決策服務有 decide")
    void interceptorAndDecider_structureContract() {
        assertThat(Arrays.stream(ScopeAccessInterceptor.class.getDeclaredMethods()).map(Method::getName))
                .contains("preHandle");
        assertThat(Arrays.stream(AccountAccessService.class.getDeclaredMethods()).map(Method::getName))
                .contains("decide");
    }
}
