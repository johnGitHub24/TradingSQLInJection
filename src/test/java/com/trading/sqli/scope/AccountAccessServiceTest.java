package com.trading.sqli.scope;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 【職責】SCOPE-003～007：{@link AccountAccessService#decide} 八步檢查完整單元測試（對照實務 {@code AccountAccessServiceSpec}）。
 * <p>【技巧】以 Mockito Spy 替換 {@code protected} 可替換點，完整涵蓋巢狀綁定、底線前綴、多值、MISMATCH、
 * NO_ROOT、OUT_OF_SCOPE、指派高階角色、filter 帶 role 放行、跨組組織與原組織未變放行。
 * <p>【概念】每一條失敗測例對應一個真實越權漏洞，確保後續重構不會悄悄拆掉守門。
 */
@DisplayName("AccountAccessService.decide 單元測試 (SCOPE-003~007)")
class AccountAccessServiceTest {

    private AccountAccessService service;
    private AccountAccessService.CallerContext northLead;
    private AccountAccessService.CallerContext admin;

    @BeforeEach
    void setUp() {
        ScopedAccountRepository repo = mock(ScopedAccountRepository.class);
        service = Mockito.spy(new AccountAccessService(repo));
        northLead = new AccountAccessService.CallerContext(
                "north_lead", List.of(AccountOptionPolicy.ROLE_TEAM_LEAD), AccountOptionPolicy.ORG_NORTH);
        admin = new AccountAccessService.CallerContext(
                "sys_admin", List.of(AccountOptionPolicy.ROLE_ADMIN), AccountOptionPolicy.ORG_HQ);

        doReturn(Optional.empty()).when(service).loadAccount(anyLong());
        doReturn(false).when(service).roleLinkExists(anyLong());
        doReturn(Optional.empty()).when(service).resolveRoleAuthority(anyString());
    }

    @Test
    @DisplayName("不帶參數、非數字 ID 與不存在帳號皆放行；ADMIN 不查範圍")
    void allow_emptyNonNumericNotFoundAndAdmin() {
        assertThat(service.decide("list", Map.of(), northLead).allowed()).isTrue();
        assertThat(service.decide("detail", params("id", "abc"), northLead).allowed()).isTrue();
        assertThat(service.decide("detail", params("id", "999999999"), northLead).allowed()).isTrue();

        doReturn(Optional.of(Map.<String, Object>of("id", 206L, "orgId", 30L))).when(service).loadAccount(206L);
        assertThat(service.decide("detail", params("id", "206"), admin).allowed()).isTrue();
        verify(service, never()).inListScope(anyString(), anyLong(), anyString(), anyLong());
    }

    @Test
    @DisplayName("SCOPE-003：範圍外或高階帳號擋下 OUT_OF_SCOPE；範圍內放行")
    void scopeCheck_outOfScopeDenied() {
        doReturn(Optional.of(Map.<String, Object>of("id", 206L, "orgId", 30L))).when(service).loadAccount(206L);
        doReturn(false).when(service).inListScope("TEAM_LEAD", 20L, "north_lead", 206L);

        AccountDecision denied = service.decide("detail", params("id", "206"), northLead);
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.reason()).isEqualTo(AccountDecision.REASON_OUT_OF_SCOPE);

        doReturn(Optional.of(Map.<String, Object>of("id", 204L, "orgId", 20L))).when(service).loadAccount(204L);
        doReturn(true).when(service).inListScope("TEAM_LEAD", 20L, "north_lead", 204L);
        assertThat(service.decide("detail", params("id", "204"), northLead).allowed()).isTrue();
    }

    @Test
    @DisplayName("SCOPE-007：雙來源指向不同帳號擋 MISMATCH；子紀錄無根擋 NO_ROOT")
    void mismatch_andNoRoot_denied() {
        doReturn(true).when(service).roleLinkExists(306L);
        doReturn(206L).when(service).loadRoleLinkAccountId(306L);

        AccountDecision mismatch = service.decide("assignRole",
                params("accountId", "204", "roleLinkId", "306", "role", "ROLE_MEMBER"), northLead);
        assertThat(mismatch.allowed()).isFalse();
        assertThat(mismatch.reason()).isEqualTo(AccountDecision.REASON_MISMATCH);

        doReturn(true).when(service).roleLinkExists(309L);
        doReturn(null).when(service).loadRoleLinkAccountId(309L);

        AccountDecision noRoot = service.decide("assignRole",
                params("roleLinkId", "309", "role", "ROLE_MEMBER"), northLead);
        assertThat(noRoot.allowed()).isFalse();
        assertThat(noRoot.reason()).isEqualTo(AccountDecision.REASON_NO_ROOT);
    }

    @Test
    @DisplayName("SCOPE-004：指派高階角色或空角色擋下；role.id 寫法同檢；list 帶 role 篩選放行")
    void assignableRole_onlyCheckedOnAssignAction() {
        doReturn(Optional.of(AccountOptionPolicy.ROLE_ADMIN)).when(service).resolveRoleAuthority("1");
        doReturn(Optional.of(AccountOptionPolicy.ROLE_MEMBER)).when(service).resolveRoleAuthority("4");

        // 高階角色（role 與 role.id 皆擋）
        assertThat(service.decide("assignRole", params("accountId", "999999999", "role", "1"), northLead).reason())
                .isEqualTo(AccountDecision.REASON_ROLE_NOT_ASSIGNABLE);
        assertThat(service.decide("assignRole", params("accountId", "999999999", "role.id", "1"), northLead).reason())
                .isEqualTo(AccountDecision.REASON_ROLE_NOT_ASSIGNABLE);
        // 空角色擋下
        assertThat(service.decide("assignRole", params("accountId", "999999999", "role", ""), northLead).reason())
                .isEqualTo(AccountDecision.REASON_ROLE_NOT_ASSIGNABLE);
        // 合法角色放行
        assertThat(service.decide("assignRole", params("accountId", "999999999", "role.id", "4"), northLead).allowed())
                .isTrue();
        // 列表篩選帶 role=ROLE_ADMIN 不可誤擋
        assertThat(service.decide("list", params("role", "ROLE_ADMIN"), northLead).allowed()).isTrue();
    }

    @Test
    @DisplayName("SCOPE-005：跨組組織擋 ORG_NOT_ALLOWED；update 且與帳號原組織相同直接放行")
    void orgOption_crossGroupDenied_unchangedAllowed() {
        // 北區組長想改成南區(30)，兩種寫法都擋
        assertThat(service.decide("update", params("account.id", "999999999", "account.org", "30"), northLead).reason())
                .isEqualTo(AccountDecision.REASON_ORG_NOT_ALLOWED);
        assertThat(service.decide("update", params("account.id", "999999999", "account.org.id", "30"), northLead).reason())
                .isEqualTo(AccountDecision.REASON_ORG_NOT_ALLOWED);
        assertThat(service.decide("update", params("sauser.id", "999999999", "sauser.organize.id", "30"), northLead).reason())
                .isEqualTo(AccountDecision.REASON_ORG_NOT_ALLOWED);

        // 帳號 208 原本在外部合作組(40)（不在北區組長清單內），若在範圍內且未改動組織應直接放行
        doReturn(Optional.of(Map.<String, Object>of("id", 208L, "orgId", 40L))).when(service).loadAccount(208L);
        doReturn(true).when(service).inListScope("TEAM_LEAD", 20L, "north_lead", 208L);
        assertThat(service.decide("update", params("account.id", "208", "account.org.id", "40"), northLead).allowed())
                .isTrue();
    }

    @Test
    @DisplayName("SCOPE-006：巢狀關聯參數與底線前綴一律擋 NESTED_BINDING（連 ADMIN 也擋）")
    void nestedBinding_andUnderscorePrefixes_blockedEvenForAdmin() {
        List<String> forbiddenKeys = List.of(
                "account.org.name",
                "sauser.organize.cntcode",
                "_account.org.isDel",
                "account._org.isDel",
                "_sauser.organize.isDel",
                "sauser._organize.isDel",
                "_account.org",
                "_account.org.id",
                "_role.id",
                "role.label"
        );
        for (String key : forbiddenKeys) {
            AccountDecision d = service.decide("update", params(key, "x"), admin);
            assertThat(d.allowed()).as("ADMIN 送 %s 仍應被擋", key).isFalse();
            assertThat(d.reason()).isEqualTo(AccountDecision.REASON_NESTED_BINDING);
            assertThat(d.param()).isEqualTo(key);
        }
    }

    @Test
    @DisplayName("SCOPE-007：多值參數擋 MULTI_VALUE；長度為 1 的陣列放行")
    void multiValue_blocked_singleElementAllowed() {
        Map<String, String[]> multi = new LinkedHashMap<>();
        multi.put("id", new String[]{"204", "206"});
        AccountDecision denied = service.decide("detail", multi, northLead);
        assertThat(denied.allowed()).isFalse();
        assertThat(denied.reason()).isEqualTo(AccountDecision.REASON_MULTI_VALUE);

        Map<String, String[]> single = new LinkedHashMap<>();
        single.put("id", new String[]{"999999999"});
        assertThat(service.decide("detail", single, northLead).allowed()).isTrue();
    }

    private static Map<String, String[]> params(String... kv) {
        Map<String, String[]> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(kv[i], new String[]{kv[i + 1]});
        }
        return map;
    }
}
