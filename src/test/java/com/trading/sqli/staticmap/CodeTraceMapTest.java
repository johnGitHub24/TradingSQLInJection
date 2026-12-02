package com.trading.sqli.staticmap;

import com.trading.sqli.staticmap.CodeTraceFixtures.CodeTrace;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 【職責】TRACE-001：前台呼叫鏈對照表 {@code code-trace.json} 的每個「類別#方法」都真的存在於程式碼。
 * <p>【技巧】不起 Spring，只用反射；入口方法需帶 {@code @RequestMapping} 家族。
 * <p>【概念】與 TradingProtection CodeTraceMapTest 同規；改 Controller／Service 方法名要同步改 JSON。
 * XSS／BAC 等可能只有 Controller 一格（chain ≥1）。
 */
@DisplayName("Code trace map unit (TRACE-001)")
class CodeTraceMapTest {

    private static final List<CodeTrace> TRACES = CodeTraceFixtures.load();

    @Test
    @DisplayName("TRACE-001: code-trace.json loads with Vulnerable/Secure action traces")
    void mapLoads_withActionTraces() {
        assertThat(TRACES).hasSize(22);
        assertThat(TRACES).extracting(CodeTrace::key)
                .contains("action:sqli-vuln", "action:sqli-secure", "action:xss-vuln",
                        "action:scope-vuln", "action:scope-secure", "action:sde-secure");
        assertThat(TRACES).extracting(CodeTrace::kind).containsOnly("HTTP");
    }

    @TestFactory
    @DisplayName("TRACE-001: every chain ref resolves to a real class#method")
    Stream<DynamicTest> everyRef_resolves() {
        return TRACES.stream().map(t -> DynamicTest.dynamicTest(t.key(), () -> {
            assertThat(t.chain()).as(t.key() + " 呼叫鏈").isNotEmpty();
            for (String ref : t.chain()) {
                assertThat(ref).as("ref 格式").matches("com\\.trading\\.sqli\\.[\\w.]+\\.[A-Z]\\w*#\\w+");
                assertThat(CodeTraceFixtures.findMethod(ref)).as(t.key() + " → " + ref).isPresent();
            }
        }));
    }

    @Test
    @DisplayName("TRACE-001: every entry and chain ref has a zh explanation, no orphans")
    void glossary_coversEveryEntryAndRef() {
        Set<String> usedEntries = TRACES.stream().map(CodeTrace::entryKey).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> usedMethods = TRACES.stream().flatMap(t -> t.chain().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, String> entries = CodeTraceFixtures.entries();
        Map<String, String> methods = CodeTraceFixtures.methods();

        assertThat(usedEntries).as("entries 缺說明").allSatisfy(k -> assertThat(entries.get(k)).as(k).isNotBlank());
        assertThat(usedMethods).as("methods 缺說明").allSatisfy(r -> assertThat(methods.get(r)).as(r).isNotBlank());
        assertThat(entries.keySet()).as("entries 多出沒用到的").isSubsetOf(usedEntries);
        assertThat(methods.keySet()).as("methods 多出沒用到的").isSubsetOf(usedMethods);
    }

    @TestFactory
    @DisplayName("TRACE-001: entry method carries @RequestMapping family")
    Stream<DynamicTest> entryMethod_hasMatchingAnnotation() {
        return TRACES.stream().map(t -> DynamicTest.dynamicTest(t.key() + " " + t.kind(), () -> {
            Method entry = CodeTraceFixtures.findMethod(t.entryRef()).orElseThrow();
            assertThat(AnnotatedElementUtils.hasAnnotation(entry, RequestMapping.class))
                    .as(t.entryRef() + " 應帶 @RequestMapping 家族").isTrue();
        }));
    }
}
