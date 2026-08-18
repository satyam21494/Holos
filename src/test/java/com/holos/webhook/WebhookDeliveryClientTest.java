package com.holos.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.events.OutboxEvent;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline every other HTTP client in this codebase already follows. */
class WebhookDeliveryClientTest {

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
    void buildBodyEmbedsTheParsedPayloadAsANestedObjectNotADoubleEncodedString() {
        WebhookDeliveryClient client = new WebhookDeliveryClient(objectMapper);
        OutboxEvent event = new OutboxEvent(
                "CallCompleted", "call-1", "acme-bank", Instant.parse("2026-01-01T00:00:00Z"),
                "{\"durationSeconds\":\"42\"}");

        String body = client.buildBody(event);

        assertThat(body).contains("\"type\":\"CallCompleted\"");
        assertThat(body).contains("\"aggregateId\":\"call-1\"");
        assertThat(body).contains("\"tenantId\":\"acme-bank\"");
        assertThat(body).contains("\"payload\":{\"durationSeconds\":\"42\"}");
    }

    @Test
    void deliverPostsTheBodyWithACorrectHmacSignatureHeader() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        AtomicReference<String> receivedSignature = new AtomicReference<>();
        AtomicReference<String> receivedContentType = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(readBody(exchange.getRequestBody()));
            receivedSignature.set(exchange.getRequestHeaders().getFirst("X-Holos-Signature"));
            receivedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        WebhookDeliveryClient client = new WebhookDeliveryClient(objectMapper);

        client.deliver(baseUrl + "/hook", "{\"hello\":\"world\"}", "my-secret");

        assertThat(receivedBody.get()).isEqualTo("{\"hello\":\"world\"}");
        assertThat(receivedContentType.get()).isEqualTo("application/json");
        assertThat(receivedSignature.get()).isEqualTo(expectedSignature("{\"hello\":\"world\"}", "my-secret"));
    }

    @Test
    void deliverThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        WebhookDeliveryClient client = new WebhookDeliveryClient(objectMapper);

        assertThatThrownBy(() -> client.deliver(baseUrl + "/hook", "{}", "secret"))
                .isInstanceOf(WebhookDeliveryException.class)
                .hasMessageContaining("500");
    }

    @Test
    void deliverThrowsWhenTheTargetIsUnreachable() {
        WebhookDeliveryClient client = new WebhookDeliveryClient(objectMapper);

        assertThatThrownBy(() -> client.deliver("http://127.0.0.1:1/hook", "{}", "secret"))
                .isInstanceOf(WebhookDeliveryException.class);
    }

    private String expectedSignature(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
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
