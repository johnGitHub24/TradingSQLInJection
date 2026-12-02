package com.trading.sqli.scope;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 【職責】SCOPE-008：{@link ScopeAccessInterceptor} 攔截器單元測試（對照實務 {@code AccountAccessInterceptorSpec}）。
 * <p>【技巧】使用 {@link MockHttpServletRequest}／{@link MockHttpServletResponse} 驗證 AJAX 與一般請求的 403 格式、
 * 放行時不寫回應，以及未進 {@link RecordScopeConfig#COVERED_CONTROLLERS} 白名單的放行契約。
 */
@DisplayName("ScopeAccessInterceptor 單元測試 (SCOPE-008)")
class ScopeAccessInterceptorTest {

    private AccountAccessService accessService;
    private ScopedAccountRepository repository;
    private ScopeAccessInterceptor interceptor;

    @BeforeEach
    void setUp() {
        accessService = mock(AccountAccessService.class);
        repository = mock(ScopedAccountRepository.class);
        interceptor = new ScopeAccessInterceptor(accessService, repository);
    }

    @Test
    @DisplayName("未進白名單的模組（draftPreview）與 Vulnerable 路徑直接放行、不呼叫 decide")
    void uncoveredOrUnmatched_skipsDecide() throws Exception {
        MockHttpServletRequest draftReq = new MockHttpServletRequest("GET", "/api/secure/draft-preview/1");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        assertThat(interceptor.preHandle(draftReq, res1, new Object())).isTrue();

        MockHttpServletRequest vulnReq = new MockHttpServletRequest("GET", "/api/vulnerable/scoped-accounts/206");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        assertThat(interceptor.preHandle(vulnReq, res2, new Object())).isTrue();

        verify(accessService, never()).decide(anyString(), any(), any());
    }

    @Test
    @DisplayName("拒絕時：AJAX 回 403 JSON 含「無權限存取此資料」；一般請求回 403 純文字")
    void denied_xhrJsonAndPlainText403() throws Exception {
        when(accessService.decide(anyString(), any(), any()))
                .thenReturn(AccountDecision.deny("id", "206", AccountDecision.REASON_OUT_OF_SCOPE));

        // AJAX 請求
        MockHttpServletRequest xhrReq = new MockHttpServletRequest("GET", "/api/secure/scoped-accounts/206");
        xhrReq.addHeader("X-Requested-With", "XMLHttpRequest");
        xhrReq.addHeader("X-Demo-User", "north_lead");
        MockHttpServletResponse xhrRes = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(xhrReq, xhrRes, new Object())).isFalse();
        assertThat(xhrRes.getStatus()).isEqualTo(403);
        assertThat(xhrRes.getContentType()).startsWith("application/json");
        assertThat(xhrRes.getContentAsString())
                .contains(ScopeAccessInterceptor.DENIED_MESSAGE)
                .contains("OUT_OF_SCOPE");

        // 一般請求
        MockHttpServletRequest plainReq = new MockHttpServletRequest("GET", "/api/secure/scoped-accounts/206");
        MockHttpServletResponse plainRes = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(plainReq, plainRes, new Object())).isFalse();
        assertThat(plainRes.getStatus()).isEqualTo(403);
        assertThat(plainRes.getContentAsString()).isEqualTo(ScopeAccessInterceptor.DENIED_MESSAGE);
    }

    @Test
    @DisplayName("放行時回傳 true 且不寫入任何回應內容")
    void allowed_returnsTrueAndWritesNothing() throws Exception {
        when(accessService.decide(anyString(), any(), any())).thenReturn(AccountDecision.allow());

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/secure/scoped-accounts/204");
        MockHttpServletResponse res = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(req, res, new Object())).isTrue();
        assertThat(res.getContentAsString()).isEmpty();
    }
}
