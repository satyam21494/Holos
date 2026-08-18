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
class SalesforceCrmClientTest {

    private HttpServer server;
    private String baseUrl;
    private final List<String> receivedMethods = new java.util.concurrent.CopyOnWriteArrayList<>();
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
    void syncUpsertsByTheConfiguredExternalIdFieldThenLogsATask() throws Exception {
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedMethods.add(exchange.getRequestMethod());
            receivedPaths.add(exchange.getRequestURI().getPath());
            receivedBodies.add(readBody(exchange.getRequestBody()));
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] payload = "{\"id\":\"00Q123\",\"success\":true,\"errors\":[]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-global", CrmProvider.SALESFORCE, "sf-token", "Phone_Number__c", baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "Loan status checked", Instant.now()));

        assertThat(receivedMethods).containsExactly("PATCH", "POST");
        // HttpServer decodes the path before handing it to the handler, so this asserts the
        // decoded form; the request itself is still real, percent-encoded, over-the-wire URL
        // encoding, unaffected by how the test server happens to expose it here.
        assertThat(receivedPaths.get(0)).isEqualTo(
                "/services/data/v59.0/sobjects/Lead/Phone_Number__c/+15550002222");
        assertThat(receivedPaths.get(1)).isEqualTo("/services/data/v59.0/sobjects/Task");
        assertThat(receivedAuth.get()).isEqualTo("Bearer sf-token");
        assertThat(receivedBodies.get(0)).contains("\"Phone\":\"+15550002222\"");
        assertThat(receivedBodies.get(1))
                .contains("\"WhoId\":\"00Q123\"")
                .contains("\"Description\":\"Loan status checked\"");
    }

    @Test
    void anUpdateWithA204ResponseLooksUpTheLeadIdBeforeLoggingTheTask() throws Exception {
        server.createContext("/", exchange -> {
            receivedMethods.add(exchange.getRequestMethod());
            receivedPaths.add(exchange.getRequestURI().getPath());
            if ("PATCH".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
            } else if ("GET".equals(exchange.getRequestMethod())) {
                byte[] payload = "{\"Id\":\"00Qexisting\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
            } else {
                exchange.sendResponseHeaders(201, -1);
                exchange.close();
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-global", CrmProvider.SALESFORCE, "sf-token", "Phone_Number__c", baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "summary", Instant.now()));

        assertThat(receivedMethods).containsExactly("PATCH", "GET", "POST");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "[{\"message\":\"invalid external id field\",\"errorCode\":\"NOT_FOUND\"}]"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-global", CrmProvider.SALESFORCE, "sf-token", "Bad_Field__c", baseUrl);

        assertThatThrownBy(() -> client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "summary", Instant.now())))
                .isInstanceOf(CrmApiException.class)
                .hasMessageContaining("invalid external id field");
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
