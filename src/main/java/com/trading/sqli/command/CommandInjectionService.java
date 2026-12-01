package com.trading.sqli.command;

import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 【職責】Command Injection Demo：字串組命令 vs 參數白名單＋ProcessBuilder 列表。
 * <p>【技巧】Windows 用 {@code cmd.exe /c echo ...}；Secure 僅允許 {@code [A-Za-z0-9._-]+}。
 * <p>【概念】CWE-78：使用者輸入進入 shell 可串接額外命令。
 */
@Service
public class CommandInjectionService {

    private static final Pattern SAFE = Pattern.compile("^[A-Za-z0-9._-]{1,32}$");

    public Map<String, Object> echoVulnerable(String input) {
        // INTENTIONALLY VULNERABLE — shell concatenation
        String command = "echo " + input;
        return runViaShell(command, false);
    }

    public Map<String, Object> echoSecure(String input) {
        if (input == null || !SAFE.matcher(input).matches()) {
            throw new IllegalArgumentException("input rejected by whitelist");
        }
        try {
            // 白名單後才拼接；仍用 /c 單一命令字串，避免 ProcessBuilder 參數切分歧義
            ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", "echo " + input);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(3, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException("timeout");
            }
            String out = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));
            return Map.of("input", input, "output", out.trim(), "secureMode", true);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("exec failed: " + ex.getMessage(), ex);
        }
    }

    private Map<String, Object> runViaShell(String command, boolean secure) {
        try {
            ProcessBuilder pb = new ProcessBuilder("cmd.exe", "/c", command);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(3, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException("timeout");
            }
            String out = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))
                    .lines().collect(Collectors.joining("\n"));
            return Map.of("command", command, "output", out.trim(), "secureMode", secure);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("exec failed: " + ex.getMessage(), ex);
        }
    }
}
