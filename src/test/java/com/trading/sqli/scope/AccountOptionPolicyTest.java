package com.trading.sqli.scope;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 【職責】SCOPE-001：{@link AccountOptionPolicy} 純邏輯單元測試（角色優先序、可指派清單、不可修改、高階排除 SQL）。
 * <p>【技巧】不啟動 Spring，直接驗證常數與靜態方法契約。
 * <p>【概念】對照實務 {@code AccountOptionPolicySpec}。
 */
@DisplayName("Scope Policy 單元測試 (SCOPE-001)")
class AccountOptionPolicyTest {

    @Test
    @DisplayName("多角色同時存在時由高到低取最高階")
    void managerType_picksHighestRole() {
        assertThat(AccountOptionPolicy.managerType(List.of("ROLE_MEMBER", "ROLE_ADMIN")))
                .isEqualTo(AccountOptionPolicy.TYPE_ADMIN);
        assertThat(AccountOptionPolicy.managerType(List.of("ROLE_TEAM_LEAD", "ROLE_HQ_MANAGER")))
                .isEqualTo(AccountOptionPolicy.TYPE_HQ);
        assertThat(AccountOptionPolicy.managerType(List.of("ROLE_MEMBER", "ROLE_TEAM_LEAD")))
                .isEqualTo(AccountOptionPolicy.TYPE_TEAM_LEAD);
        assertThat(AccountOptionPolicy.managerType(List.of("ROLE_MEMBER")))
                .isEqualTo(AccountOptionPolicy.TYPE_MEMBER);
        assertThat(AccountOptionPolicy.managerType(List.of())).isNull();
        assertThat(AccountOptionPolicy.managerType(null)).isNull();
    }

    @Test
    @DisplayName("各類型可指派清單正確、ADMIN 為 null、null 類型回空集合、回傳集合不可修改")
    void assignableAuthorities_rulesAndUnmodifiable() {
        assertThat(AccountOptionPolicy.assignableAuthorities(AccountOptionPolicy.TYPE_ADMIN)).isNull();
        assertThat(AccountOptionPolicy.assignableAuthorities(AccountOptionPolicy.TYPE_HQ))
                .containsExactly(AccountOptionPolicy.ROLE_TEAM_LEAD, AccountOptionPolicy.ROLE_MEMBER);
        assertThat(AccountOptionPolicy.assignableAuthorities(AccountOptionPolicy.TYPE_TEAM_LEAD))
                .containsExactly(AccountOptionPolicy.ROLE_MEMBER);
        assertThat(AccountOptionPolicy.assignableAuthorities(AccountOptionPolicy.TYPE_MEMBER)).isEmpty();
        assertThat(AccountOptionPolicy.assignableAuthorities(null)).isEmpty();

        Set<String> hqSet = AccountOptionPolicy.assignableAuthorities(AccountOptionPolicy.TYPE_HQ);
        assertThatThrownBy(() -> hqSet.add(AccountOptionPolicy.ROLE_ADMIN))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("higherAuthorities 依階層排除高階角色，notHigherSql 僅用常數並驗別名")
    void higherAuthorities_andSql() {
        assertThat(AccountOptionPolicy.higherAuthorities(AccountOptionPolicy.TYPE_ADMIN)).isEmpty();
        assertThat(AccountOptionPolicy.higherAuthorities(AccountOptionPolicy.TYPE_HQ))
                .containsExactly(AccountOptionPolicy.ROLE_ADMIN);
        assertThat(AccountOptionPolicy.higherAuthorities(AccountOptionPolicy.TYPE_TEAM_LEAD))
                .containsExactly(AccountOptionPolicy.ROLE_ADMIN, AccountOptionPolicy.ROLE_HQ_MANAGER);

        String leadSql = AccountOptionPolicy.notHigherSql(AccountOptionPolicy.TYPE_TEAM_LEAD, "a");
        assertThat(leadSql).contains("NOT EXISTS")
                .contains("'ROLE_ADMIN'")
                .contains("'ROLE_HQ_MANAGER'")
                .contains("sr.account_id = a.id");

        assertThat(AccountOptionPolicy.notHigherSql(AccountOptionPolicy.TYPE_ADMIN, "a")).isEqualTo("1 = 1");
        assertThatThrownBy(() -> AccountOptionPolicy.notHigherSql(AccountOptionPolicy.TYPE_HQ, "a; DROP TABLE users"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("allowedOrgIds 依角色與呼叫者組別回傳允許組織")
    void allowedOrgIds_byType() {
        assertThat(AccountOptionPolicy.allowedOrgIds(AccountOptionPolicy.TYPE_ADMIN, 10L)).isNull();
        assertThat(AccountOptionPolicy.allowedOrgIds(AccountOptionPolicy.TYPE_HQ, 10L))
                .containsExactly(AccountOptionPolicy.ORG_HQ, AccountOptionPolicy.ORG_NORTH, AccountOptionPolicy.ORG_SOUTH);
        assertThat(AccountOptionPolicy.allowedOrgIds(AccountOptionPolicy.TYPE_TEAM_LEAD, AccountOptionPolicy.ORG_NORTH))
                .containsExactly(AccountOptionPolicy.ORG_NORTH);
        assertThat(AccountOptionPolicy.allowedOrgIds(AccountOptionPolicy.TYPE_TEAM_LEAD, null)).isEmpty();
        assertThat(AccountOptionPolicy.allowedOrgIds(AccountOptionPolicy.TYPE_MEMBER, AccountOptionPolicy.ORG_NORTH))
                .isEmpty();
    }
}
