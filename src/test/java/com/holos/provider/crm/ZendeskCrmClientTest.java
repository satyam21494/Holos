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
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same discipline every other HTTP CRM
 * client in this codebase follows. Two calls now, matching Zendesk's own confirmed contract (see
 * {@link ZendeskCrmClient}'s own javadoc): upsert the requester via {@code create_or_update} keyed
 * on {@code external_id} (Zendesk has no phone-based match), then create the ticket referencing that
 * requester by {@code requester_id} rather than an inline object. */
class ZendeskCrmClientTest {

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
    void syncUpsertsTheRequesterByExternalIdThenCreatesATicketReferencingItsRealId() throws Exception {
        List<String> receivedPaths = new CopyOnWriteArrayList<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> userBody = new AtomicReference<>();
        AtomicReference<String> ticketBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            receivedPaths.add(path);
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String responseBody;
            if (path.endsWith("/users/create_or_update")) {
                userBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"user\":{\"id\":8929981612030}}";
            } else {
                ticketBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"ticket\":{\"id\":42}}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        ZendeskCrmClient client = new ZendeskCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.ZENDESK, "zendesk-token", null, baseUrl);
        CrmInteraction interaction = new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Called about a card block", Instant.now());

        client.sync(connection, interaction);

        assertThat(receivedPaths)
                .contains("/api/v2/users/create_or_update")
                .contains("/api/v2/tickets.json");
        assertThat(receivedAuth.get()).isEqualTo("Bearer zendesk-token");

        JsonNode user = objectMapper.readTree(userBody.get()).path("user");
        assertThat(user.path("name").asText()).isEqualTo("Priya");
        assertThat(user.path("phone").asText()).isEqualTo("+919000000000");
        assertThat(user.path("external_id").asText()).isEqualTo("+919000000000");

        JsonNode ticket = objectMapper.readTree(ticketBody.get()).path("ticket");
        assertThat(ticket.path("requester_id").asLong()).isEqualTo(8929981612030L);
        assertThat(ticket.path("comment").path("body").asText()).isEqualTo("Called about a card block");
        assertThat(ticket.path("comment").path("public").asBoolean()).isFalse();
    }

    @Test
    void syncThrowsWhenTheRequesterUpsertFailsBeforeEverAttemptingATicket() throws Exception {
        List<String> receivedPaths = new CopyOnWriteArrayList<>();
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            byte[] payload = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(422, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        ZendeskCrmClient client = new ZendeskCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.ZENDESK, "zendesk-token", null, baseUrl);
        CrmInteraction interaction = new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now());

        assertThatThrownBy(() -> client.sync(connection, interaction))
                .isInstanceOf(CrmApiException.class);
        assertThat(receivedPaths).containsExactly("/api/v2/users/create_or_update");
    }

    @Test
    void syncThrowsWhenTicketCreationFailsAfterARealRequesterWasAlreadyUpserted() throws Exception {
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            int status;
            String responseBody;
            if (path.endsWith("/users/create_or_update")) {
                status = 201;
                responseBody = "{\"user\":{\"id\":8929981612030}}";
            } else {
                status = 422;
                responseBody = "{\"description\":\"Comment body cannot be blank\"}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        ZendeskCrmClient client = new ZendeskCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-bank", CrmProvider.ZENDESK, "zendesk-token", null, baseUrl);
        CrmInteraction interaction = new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now());

        assertThatThrownBy(() -> client.sync(connection, interaction))
                .isInstanceOf(CrmApiException.class)
                .hasMessageContaining("Comment body cannot be blank");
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
