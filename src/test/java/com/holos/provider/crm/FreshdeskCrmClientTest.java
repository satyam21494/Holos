package com.holos.provider.crm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Against a real local {@code HttpServer}, not a mock — the same discipline every other HTTP CRM
 * client in this codebase follows. This is also the regression test for the H3 finding: the
 * requester's name/phone must be top-level ticket fields, not nested under a {@code requester}
 * object — that shape is Zendesk's, and Freshdesk would have silently dropped the customer's
 * identity from every ticket rather than rejecting the request.
 */
class FreshdeskCrmClientTest {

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
    void syncCreatesATicketWithTheRequesterAsTopLevelFields() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"id\":42}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        FreshdeskCrmClient client = new FreshdeskCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.FRESHDESK, "freshdesk-key", null, baseUrl);
        CrmInteraction interaction = new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Called about a card block", Instant.now());

        client.sync(connection, interaction);

        assertThat(receivedPath.get()).isEqualTo("/api/v2/tickets");
        assertThat(receivedAuth.get()).startsWith("Basic ");

        JsonNode body = objectMapper.readTree(receivedBody.get());
        assertThat(body.path("requester").isMissingNode()).isTrue();
        assertThat(body.path("name").asText()).isEqualTo("Priya");
        assertThat(body.path("phone").asText()).isEqualTo("+919000000000");
        assertThat(body.path("description").asText()).isEqualTo("Called about a card block");
        assertThat(body.path("subject").asText()).contains("Priya");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(422, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        FreshdeskCrmClient client = new FreshdeskCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.FRESHDESK, "freshdesk-key", null, baseUrl);
        CrmInteraction interaction = new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now());

        assertThatThrownBy(() -> client.sync(connection, interaction))
                .isInstanceOf(CrmApiException.class);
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
