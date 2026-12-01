package com.trading.sqli.ssrf;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * 【職責】SSRF Demo 本機靶伺服器（動態埠，避免固定埠與雙測試上下文衝突）。
 * <p>【技巧】{@code InetSocketAddress(127.0.0.1, 0)} 由 OS 分配埠；路徑固定 {@code /ok}。
 * <p>【概念】Vulnerable／Secure 皆可打此靶；勿自打應用埠以免死鎖。
 */
@Component
public class DemoSsrfTargetServer {

    private static final Logger log = LoggerFactory.getLogger(DemoSsrfTargetServer.class);

    private HttpServer server;
    private int port;

    @PostConstruct
    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", exchange -> {
            byte[] body = "{\"ok\":true,\"demo\":\"ssrf-target\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.setExecutor(Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "ssrf-demo-target");
            t.setDaemon(true);
            return t;
        }));
        server.start();
        port = server.getAddress().getPort();
        log.info("SSRF demo target UP at {}", getOkUrl());
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public int getPort() {
        return port;
    }

    public String getOkUrl() {
        return "http://127.0.0.1:" + port + "/ok";
    }
}
