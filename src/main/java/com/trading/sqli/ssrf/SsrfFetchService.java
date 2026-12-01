package com.trading.sqli.ssrf;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 【職責】SSRF Demo：任意 URL 抓取 vs 主機／路徑白名單。
 * <p>【技巧】Secure 僅允許 {@code 127.0.0.1|localhost} + path {@code /ok}（本機靶）。
 * <p>【概念】CWE-918；靶埠見 {@link DemoSsrfTargetServer}。
 */
@Service
public class SsrfFetchService {

    private static final Set<String> ALLOWED_HOSTS = Set.of("127.0.0.1", "localhost");

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public Map<String, Object> fetchVulnerable(String url) {
        return fetch(url, false);
    }

    public Map<String, Object> fetchSecure(String url) {
        return fetch(url, true);
    }

    private Map<String, Object> fetch(String url, boolean secure) {
        try {
            URI uri = URI.create(url);
            if (secure) {
                assertSafe(uri);
            }
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            if (body != null && body.length() > 400) {
                body = body.substring(0, 400) + "...";
            }
            return Map.of(
                    "url", url,
                    "status", response.statusCode(),
                    "bodyPreview", body == null ? "" : body,
                    "secureMode", secure);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("fetch failed: " + ex.getMessage(), ex);
        }
    }

    private void assertSafe(URI uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new IllegalArgumentException("scheme not allowed");
        }
        String host = uri.getHost();
        if (host == null || !ALLOWED_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("host not allowlisted");
        }
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (!"/ok".equals(path)) {
            throw new IllegalArgumentException("path not allowlisted");
        }
    }
}
