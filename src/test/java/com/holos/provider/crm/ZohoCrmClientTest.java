package com.holos.provider.crm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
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

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline every other HTTP client in this codebase already follows. */
class ZohoCrmClientTest {

    private HttpServer server;
    private String baseUrl;
    private final List<String> receivedPaths = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final List<String> receivedBodies = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void syncUpsertsTheLeadByMobileThenAddsANote() throws Exception {
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            receivedBodies.add(readBody(exchange.getRequestBody()));
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] payload = ("{\"data\":[{\"code\":\"SUCCESS\",\"action\":\"insert\","
                    + "\"details\":{\"id\":\"5725767000000524157\"},\"status\":\"success\"}]}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        ZohoCrmClient client = new ZohoCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.ZOHO, "zoho-token", null, baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Balance inquiry, verified via OTP", Instant.now()));

        assertThat(receivedPaths).containsExactly("/crm/v6/Leads/upsert", "/crm/v6/Leads/5725767000000524157/Notes");
        assertThat(receivedAuth.get()).isEqualTo("Zoho-oauthtoken zoho-token");
        assertThat(receivedBodies.get(0))
                .contains("\"Mobile\":\"+919000000000\"")
                .contains("\"Last_Name\":\"Priya\"")
                .contains("\"duplicate_check_fields\":[\"Mobile\"]");
        assertThat(receivedBodies.get(1)).contains("\"Note_Content\":\"Balance inquiry, verified via OTP\"");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"data\":[{\"message\":\"invalid mobile number\"}]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        ZohoCrmClient client = new ZohoCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.ZOHO, "zoho-token", null, baseUrl);

        assertThatThrownBy(() -> client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now())))
                .isInstanceOf(CrmApiException.class)
                .hasMessageContaining("invalid mobile number");
    }

    private void resolveBaseUrl() {
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}
