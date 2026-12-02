package com.trading.sqli.path;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 【職責】Path Traversal Demo：不安全路徑拼接 vs 正規化＋jail。
 * <p>【技巧】種子檔在 classpath {@code demo-files/}，執行時複製到暫存根目錄。
 * <p>【概念】CWE-22：{@code ../} 可讀出 jail 外檔案。
 */
@Service
public class PathTraversalService {

    private final Path root;

    public PathTraversalService() throws IOException {
        this.root = Files.createTempDirectory("sqli-demo-files-");
        copy("public.txt", "hello-public");
        copy("notes/ok.txt", "nested-ok");
        // LAB-FIXTURE（C 級）：secret sits next to root parent to demonstrate traversal target（虛構內容，非真實機密）
        Files.writeString(root.getParent().resolve("secret-outside.txt"),
                "TOP-SECRET-DEMO", StandardCharsets.UTF_8);
    }

    private void copy(String relative, String content) throws IOException {
        Path target = root.resolve(relative);
        Files.createDirectories(target.getParent());
        Files.writeString(target, content, StandardCharsets.UTF_8);
        // also keep classpath resource available for docs
        new ClassPathResource("demo-files/.keep");
    }

    public Map<String, Object> readVulnerable(String name) {
        try {
            // INTENTIONALLY VULNERABLE
            Path target = root.resolve(name).normalize();
            String content = Files.readString(target, StandardCharsets.UTF_8);
            return Map.of("name", name, "content", content, "secureMode", false);
        } catch (IOException ex) {
            throw new IllegalStateException("read failed", ex);
        }
    }

    public Map<String, Object> readSecure(String name) {
        try {
            Path target = root.resolve(name).normalize().toAbsolutePath();
            Path jail = root.toAbsolutePath().normalize();
            if (!target.startsWith(jail)) {
                throw new IllegalArgumentException("path escapes jail");
            }
            if (!Files.exists(target) || !Files.isRegularFile(target)) {
                throw new IllegalArgumentException("not found");
            }
            String content = Files.readString(target, StandardCharsets.UTF_8);
            return Map.of("name", name, "content", content, "secureMode", true);
        } catch (IOException ex) {
            throw new IllegalStateException("read failed", ex);
        }
    }

    Path rootForTest() {
        return root;
    }
}
