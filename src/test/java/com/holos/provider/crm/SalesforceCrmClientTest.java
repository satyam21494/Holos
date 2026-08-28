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
import java.net.URLDecoder;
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
 * SOQL-query-then-create-or-update now, not upsert-by-External-ID-field (see
 * {@link SalesforceCrmClient}'s own javadoc for why: that endpoint needs a tenant-side custom-field
 * pre-configuration a token-only integration should never require) -- {@link CrmConnection} no
 * longer needs a {@code secondaryCredential} for Salesforce at all. */
class SalesforceCrmClientTest {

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
    void syncCreatesANewLeadWhenTheSoqlQueryFindsNoExistingOne() throws Exception {
        List<String> methods = new CopyOnWriteArrayList<>();
        List<String> paths = new CopyOnWriteArrayList<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> queryString = new AtomicReference<>();
        AtomicReference<String> createBody = new AtomicReference<>();
        AtomicReference<String> taskBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            methods.add(exchange.getRequestMethod());
            paths.add(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            String responseBody;
            int status;
            if ("GET".equals(exchange.getRequestMethod())) {
                queryString.set(exchange.getRequestURI().getRawQuery());
                status = 200;
                responseBody = "{\"totalSize\":0,\"done\":true,\"records\":[]}";
            } else if (exchange.getRequestURI().getPath().endsWith("/sobjects/Lead")) {
                status = 201;
                createBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"id\":\"00Q123\",\"success\":true,\"errors\":[]}";
            } else {
                status = 201;
                taskBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"id\":\"task-1\",\"success\":true,\"errors\":[]}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.SALESFORCE, "sf-token", null, baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "Loan status checked", Instant.now()));

        assertThat(methods).containsExactly("GET", "POST", "POST");
        assertThat(paths.get(0)).isEqualTo("/services/data/v59.0/query");
        assertThat(URLDecoder.decode(queryString.get(), StandardCharsets.UTF_8))
                .contains("SELECT Id FROM Lead WHERE Phone = '+15550002222'");
        assertThat(paths.get(1)).isEqualTo("/services/data/v59.0/sobjects/Lead");
        assertThat(receivedAuth.get()).isEqualTo("Bearer sf-token");
        assertThat(createBody.get()).contains("\"Phone\":\"+15550002222\"");
        assertThat(taskBody.get())
                .contains("\"WhoId\":\"00Q123\"")
                .contains("\"Description\":\"Loan status checked\"");
    }

    @Test
    void syncUpdatesTheExistingLeadWhenTheSoqlQueryFindsOne() throws Exception {
        List<String> methods = new CopyOnWriteArrayList<>();
        List<String> paths = new CopyOnWriteArrayList<>();
        AtomicReference<String> updateBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            methods.add(exchange.getRequestMethod());
            paths.add(exchange.getRequestURI().getPath());
            if ("GET".equals(exchange.getRequestMethod())) {
                byte[] payload = "{\"totalSize\":1,\"done\":true,\"records\":[{\"Id\":\"00Qexisting\"}]}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
            } else if ("PATCH".equals(exchange.getRequestMethod())) {
                updateBody.set(readBody(exchange.getRequestBody()));
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
            } else {
                byte[] payload = "{\"id\":\"task-1\",\"success\":true,\"errors\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(201, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.SALESFORCE, "sf-token", null, baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "Second call", Instant.now()));

        assertThat(methods).containsExactly("GET", "PATCH", "POST");
        assertThat(paths.get(1)).isEqualTo("/services/data/v59.0/sobjects/Lead/00Qexisting");
        assertThat(updateBody.get()).contains("\"Phone\":\"+15550002222\"");
    }

    @Test
    void aPhoneNumberContainingASingleQuoteIsEscapedInTheSoqlQuery() throws Exception {
        AtomicReference<String> queryString = new AtomicReference<>();
        server.createContext("/", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                queryString.set(exchange.getRequestURI().getRawQuery());
                byte[] payload = "{\"totalSize\":0,\"done\":true,\"records\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
            } else {
                byte[] payload = "{\"id\":\"00Q123\",\"success\":true,\"errors\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(201, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.SALESFORCE, "sf-token", null, baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-global", "+1555' OR '1'='1", "Jordan", "summary", Instant.now()));

        assertThat(URLDecoder.decode(queryString.get(), StandardCharsets.UTF_8))
                .contains("Phone = '+1555\\' OR \\'1\\'=\\'1'");
    }

    @Test
    void syncThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                byte[] payload = "{\"totalSize\":0,\"done\":true,\"records\":[]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, payload.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(payload);
                }
                return;
            }
            byte[] payload = "[{\"message\":\"REQUIRED_FIELD_MISSING\",\"errorCode\":\"REQUIRED_FIELD_MISSING\"}]"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        SalesforceCrmClient client = new SalesforceCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection("acme-global", CrmProvider.SALESFORCE, "sf-token", null, baseUrl);

        assertThatThrownBy(() -> client.sync(connection, new CrmInteraction(
                "acme-global", "+15550002222", "Jordan", "summary", Instant.now())))
                .isInstanceOf(CrmApiException.class)
                .hasMessageContaining("REQUIRED_FIELD_MISSING");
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
