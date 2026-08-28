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
 * reimplementation" discipline every other HTTP client in this codebase already follows. */
class LeadSquaredCrmClientTest {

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
    void syncPostsAttributeValuePairsWithAccessKeyAndSecretKeyAsQueryParams() throws Exception {
        AtomicReference<String> receivedQuery = new AtomicReference<>();
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedQuery.set(exchange.getRequestURI().getQuery());
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"Status\":\"Success\",\"Message\":{\"Id\":\"lead-123\",\"AffectedRows\":1}}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "my-access-key", "my-secret-key", baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Balance inquiry", Instant.now()));

        assertThat(receivedPath.get()).isEqualTo("/v2/LeadManagement.svc/Lead.CreateOrUpdate");
        assertThat(receivedQuery.get()).contains("accessKey=my-access-key").contains("secretKey=my-secret-key");
        assertThat(receivedBody.get())
                .contains("\"Attribute\":\"Phone\"")
                .contains("\"Value\":\"+919000000000\"")
                .contains("\"Attribute\":\"FirstName\"");
    }

    @Test
    void syncThrowsWhenTheResponseStatusIsNotSuccessEvenWithAn2xxHttpStatus() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"Status\":\"Error\",\"ExceptionMessage\":\"Invalid phone number\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "my-access-key", "my-secret-key", baseUrl);

        assertThatThrownBy(() -> client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now())))
                .isInstanceOf(CrmApiException.class);
    }

    @Test
    void syncThrowsOnANonSuccessHttpStatus() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"ExceptionMessage\":\"invalid access key\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(401, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "bad-key", "bad-secret", baseUrl);

        assertThatThrownBy(() -> client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "summary", Instant.now())))
                .isInstanceOf(CrmApiException.class)
                .hasMessageContaining("invalid access key");
    }

    @Test
    void syncWithAnActivityConfigPostsTheLeadThenLogsAnActivityAgainstItsRealProspectId() throws Exception {
        List<String> receivedPaths = new CopyOnWriteArrayList<>();
        AtomicReference<String> activityBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            receivedPaths.add(path);
            String responseBody;
            if (path.endsWith("Lead.CreateOrUpdate")) {
                responseBody = "{\"Status\":\"Success\",\"Message\":{\"Id\":\"prospect-abc\",\"AffectedRows\":1}}";
            } else {
                activityBody.set(readBody(exchange.getRequestBody()));
                responseBody = "{\"Status\":\"Success\",\"Message\":{\"Id\":\"activity-xyz\"}}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "my-access-key", "my-secret-key", baseUrl, "163");
        Instant occurredAt = Instant.parse("2026-08-29T10:15:30Z");

        client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Balance inquiry resolved", occurredAt));

        assertThat(receivedPaths)
                .contains("/v2/LeadManagement.svc/Lead.CreateOrUpdate")
                .contains("/v2/ProspectActivity.svc/Create");
        assertThat(activityBody.get())
                .contains("\"RelatedProspectId\":\"prospect-abc\"")
                .contains("\"ActivityEvent\":163")
                .contains("\"ActivityNote\":\"Balance inquiry resolved\"")
                .contains("\"ActivityDateTime\":\"2026-08-29 10:15:30\"");
    }

    @Test
    void syncWithNoActivityConfigOnlyUpsertsTheLeadExactlyLikeBeforeActivityLoggingExisted() throws Exception {
        List<String> receivedPaths = new CopyOnWriteArrayList<>();
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            byte[] payload = "{\"Status\":\"Success\",\"Message\":{\"Id\":\"prospect-abc\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "my-access-key", "my-secret-key", baseUrl);

        client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Balance inquiry", Instant.now()));

        assertThat(receivedPaths).containsExactly("/v2/LeadManagement.svc/Lead.CreateOrUpdate");
    }

    @Test
    void anActivityLoggingFailureDoesNotFailTheSyncSinceTheLeadUpsertAlreadySucceeded() throws Exception {
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            int status;
            String responseBody;
            if (path.endsWith("Lead.CreateOrUpdate")) {
                status = 200;
                responseBody = "{\"Status\":\"Success\",\"Message\":{\"Id\":\"prospect-abc\"}}";
            } else {
                status = 400;
                responseBody = "{\"ExceptionMessage\":\"Invalid ActivityEvent\"}";
            }
            byte[] payload = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "my-access-key", "my-secret-key", baseUrl, "999999");

        // Does not throw -- the lead upsert (the important half) already succeeded.
        client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Balance inquiry", Instant.now()));
    }

    @Test
    void aNonNumericActivityConfigDoesNotFailTheSyncEither() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"Status\":\"Success\",\"Message\":{\"Id\":\"prospect-abc\"}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        LeadSquaredCrmClient client = new LeadSquaredCrmClient(objectMapper, baseUrl);
        CrmConnection connection = new CrmConnection(
                "acme-bank", CrmProvider.LEADSQUARED, "my-access-key", "my-secret-key", baseUrl, "not-a-number");

        client.sync(connection, new CrmInteraction(
                "acme-bank", "+919000000000", "Priya", "Balance inquiry", Instant.now()));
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
