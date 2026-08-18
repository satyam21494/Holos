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
class HubSpotCrmClientTest {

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
    void syncUpsertsTheContactByPhoneThenAddsANoteAssociatedToIt() throws Exception {
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            receivedBodies.add(readBody(exchange.getRequestBody()));
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] payload = "{\"results\":[{\"id\":\"contact-789\"}]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HubSpotCrmClient client = new HubSpotCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.HUBSPOT, "hubspot-token", null, null);

        client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "Card block completed", Instant.now()));

        assertThat(receivedPaths).containsExactly(
                "/crm/v3/objects/contacts/batch/upsert", "/crm/v3/objects/notes");
        assertThat(receivedAuth.get()).isEqualTo("Bearer hubspot-token");
        assertThat(receivedBodies.get(0))
                .contains("\"idProperty\":\"phone\"")
                .contains("\"phone\":\"+15550002222\"");
        assertThat(receivedBodies.get(1))
                .contains("\"hs_note_body\":\"Card block completed\"")
                .contains("\"associationTypeId\":202")
                .contains("\"id\":\"contact-789\"");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"phone is not a unique property\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HubSpotCrmClient client = new HubSpotCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.HUBSPOT, "hubspot-token", null, null);

        assertThatThrownBy(() -> client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "summary", Instant.now())))
                .isInstanceOf(CrmApiException.class)
                .hasMessageContaining("phone is not a unique property");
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
