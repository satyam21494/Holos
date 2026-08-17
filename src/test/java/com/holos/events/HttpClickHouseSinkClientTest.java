package com.holos.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.ClickHouseRelayProperties;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HttpClickHouseSinkClientTest {

    private HttpServer server;
    private ClickHouseRelayProperties properties;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        properties = new ClickHouseRelayProperties();
        properties.setDatabase("holos_analytics");
        properties.setUsername("holos");
        properties.setPassword("holos-secret");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void postsAnInsertQueryWithAuthHeadersAndOneJsonLinePerRow() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        AtomicReference<String> receivedQuery = new AtomicReference<>();
        AtomicReference<String> receivedUser = new AtomicReference<>();
        AtomicReference<String> receivedKey = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedQuery.set(exchange.getRequestURI().getRawQuery());
            receivedUser.set(exchange.getRequestHeaders().getFirst("X-ClickHouse-User"));
            receivedKey.set(exchange.getRequestHeaders().getFirst("X-ClickHouse-Key"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        properties.setUrl("http://127.0.0.1:" + server.getAddress().getPort());
        HttpClickHouseSinkClient client = new HttpClickHouseSinkClient(new ObjectMapper(), properties);

        client.insert(List.of(
                new CallEventRow(
                        "evt_1", "acme-bank", "call-1", "CallCompleted",
                        Instant.parse("2026-01-01T12:00:00.500Z"), "{\"durationSeconds\":\"42\"}"
                ),
                new CallEventRow(
                        "evt_2", "acme-bank", "call-2", "CallCompleted",
                        Instant.parse("2026-01-01T12:05:00.000Z"), "{\"durationSeconds\":\"10\"}"
                )
        ));

        assertThat(receivedUser.get()).isEqualTo("holos");
        assertThat(receivedKey.get()).isEqualTo("holos-secret");
        assertThat(receivedQuery.get())
                .contains("INSERT+INTO+holos_analytics.call_events+FORMAT+JSONEachRow");
        List<String> lines = receivedBody.get().lines().toList();
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0))
                .contains("\"event_id\":\"evt_1\"")
                .contains("\"call_id\":\"call-1\"")
                .contains("\"occurred_at\":\"2026-01-01 12:00:00.500\"")
                .contains("\"payload\":\"{\\\"durationSeconds\\\":\\\"42\\\"}\"");
    }

    @Test
    void emptyRowsSendNoRequestAtAll() {
        server.createContext("/", exchange -> {
            throw new AssertionError("should not have been called for an empty batch");
        });
        server.start();
        properties.setUrl("http://127.0.0.1:" + server.getAddress().getPort());
        HttpClickHouseSinkClient client = new HttpClickHouseSinkClient(new ObjectMapper(), properties);

        client.insert(List.of());
    }

    @Test
    void aNonSuccessStatusThrowsClickHouseSinkException() {
        server.createContext("/", exchange -> {
            byte[] payload = "DB::Exception: syntax error".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        properties.setUrl("http://127.0.0.1:" + server.getAddress().getPort());
        HttpClickHouseSinkClient client = new HttpClickHouseSinkClient(new ObjectMapper(), properties);

        assertThatThrownBy(() -> client.insert(List.of(
                new CallEventRow("evt_1", "acme-bank", "call-1", "CallCompleted", Instant.now(), "{}")
        )))
                .isInstanceOf(ClickHouseSinkException.class)
                .hasMessageContaining("syntax error");
    }

    private String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}
