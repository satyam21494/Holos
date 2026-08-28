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
 * Search-then-create-or-update now, not {@code idProperty} upsert (see {@link HubSpotCrmClient}'s
 * own javadoc for why: that endpoint needs a tenant-side unique-property pre-configuration a
 * token-only integration should never require). */
class HubSpotCrmClientTest {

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
    void syncCreatesANewContactWhenSearchFindsNone() throws Exception {
        List<String> paths = new CopyOnWriteArrayList<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> searchBody = new AtomicReference<>();
        AtomicReference<String> createBody = new AtomicReference<>();
        AtomicReference<String> noteBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            paths.add(path);
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String responseBody;
            if (path.endsWith("/contacts/search")) {
                searchBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"total\":0,\"results\":[]}";
            } else if (path.endsWith("/notes")) {
                noteBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"id\":\"note-1\"}";
            } else {
                createBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"id\":\"contact-789\"}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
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

        assertThat(paths).containsExactly(
                "/crm/v3/objects/contacts/search", "/crm/v3/objects/contacts", "/crm/v3/objects/notes");
        assertThat(receivedAuth.get()).isEqualTo("Bearer hubspot-token");
        assertThat(searchBody.get())
                .contains("\"propertyName\":\"phone\"")
                .contains("\"value\":\"+15550002222\"");
        assertThat(createBody.get())
                .doesNotContain("idProperty")
                .contains("\"phone\":\"+15550002222\"");
        assertThat(noteBody.get())
                .contains("\"hs_note_body\":\"Card block completed\"")
                .contains("\"associationTypeId\":202")
                .contains("\"id\":\"contact-789\"");
    }

    @Test
    void syncUpdatesTheExistingContactWhenSearchFindsOne() throws Exception {
        List<String> paths = new CopyOnWriteArrayList<>();
        AtomicReference<String> updateBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            paths.add(path);
            String responseBody;
            if (path.endsWith("/contacts/search")) {
                responseBody = "{\"total\":1,\"results\":[{\"id\":\"existing-contact\"}]}";
            } else if (path.endsWith("/notes")) {
                responseBody = "{\"id\":\"note-1\"}";
            } else {
                updateBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"id\":\"existing-contact\"}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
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
                "acme-global", "+15550002222", "Jordan", "Second call", Instant.now()));

        assertThat(paths).contains("/crm/v3/objects/contacts/existing-contact");
        assertThat(updateBody.get()).contains("\"phone\":\"+15550002222\"");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.endsWith("/contacts/search")) {
                byte[] payload = "{\"total\":0,\"results\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
                return;
            }
            byte[] payload = "{\"message\":\"Property values were not valid\"}".getBytes(StandardCharsets.UTF_8);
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
                .hasMessageContaining("Property values were not valid");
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
