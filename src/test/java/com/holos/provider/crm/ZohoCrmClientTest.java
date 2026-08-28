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
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline every other HTTP client in this codebase already follows.
 * Search-then-create-or-update now, not {@code duplicate_check_fields} upsert (see
 * {@link ZohoCrmClient}'s own javadoc for why: that endpoint needs a tenant-side unique-field
 * pre-configuration a token-only integration should never require). */
class ZohoCrmClientTest {

    private HttpServer server;
    private String baseUrl;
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
    void syncCreatesANewLeadWhenSearchFindsNoExistingOne() throws Exception {
        List<String> paths = new CopyOnWriteArrayList<>();
        AtomicReference<String> createBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            paths.add(path);
            String responseBody;
            if (path.endsWith("/search")) {
                responseBody = "{\"data\":[]}";
            } else if (path.endsWith("/Notes")) {
                responseBody = "{\"data\":[{\"code\":\"SUCCESS\"}]}";
            } else {
                createBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"data\":[{\"code\":\"SUCCESS\",\"details\":{\"id\":\"5725767000000524157\"}}]}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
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

        assertThat(paths).anyMatch(p -> p.contains("/Leads/search"));
        assertThat(paths).contains("/crm/v6/Leads", "/crm/v6/Leads/5725767000000524157/Notes");
        assertThat(createBody.get())
                .contains("\"Mobile\":\"+919000000000\"")
                .contains("\"Last_Name\":\"Priya\"")
                .doesNotContain("duplicate_check_fields");
    }

    @Test
    void syncUpdatesTheExistingLeadWhenSearchFindsOne() throws Exception {
        List<String> paths = new CopyOnWriteArrayList<>();
        AtomicReference<String> updateBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            paths.add(path);
            String responseBody;
            if (path.endsWith("/search")) {
                responseBody = "{\"data\":[{\"id\":\"5725767000000999999\"}]}";
            } else if (path.endsWith("/Notes")) {
                responseBody = "{\"data\":[{\"code\":\"SUCCESS\"}]}";
            } else {
                updateBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"data\":[{\"code\":\"SUCCESS\",\"details\":{\"id\":\"5725767000000999999\"}}]}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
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
                "acme-bank", "+919000000000", "Priya", "Second call", Instant.now()));

        assertThat(paths).contains("/crm/v6/Leads/5725767000000999999", "/crm/v6/Leads/5725767000000999999/Notes");
        assertThat(updateBody.get()).contains("\"Mobile\":\"+919000000000\"");
    }

    @Test
    void aBareNoContentSearchResponseIsTreatedAsNoExistingLead() throws Exception {
        List<String> paths = new CopyOnWriteArrayList<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            paths.add(path);
            if (path.endsWith("/search")) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            String responseBody = path.endsWith("/Notes")
                    ? "{\"data\":[{\"code\":\"SUCCESS\"}]}"
                    : "{\"data\":[{\"code\":\"SUCCESS\",\"details\":{\"id\":\"new-lead-id\"}}]}";
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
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
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now()));

        assertThat(paths).contains("/crm/v6/Leads");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith("/search")) {
                byte[] payload = "{\"data\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
                return;
            }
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
