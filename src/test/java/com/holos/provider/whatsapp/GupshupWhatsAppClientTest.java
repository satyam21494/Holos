package com.holos.provider.whatsapp;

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
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline every other provider client in this codebase already follows. */
class GupshupWhatsAppClientTest {

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendPostsToTheMsgEndpointWithTheApiKeyHeaderAndAJsonMessageField() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedApiKey = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedApiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"status\":\"submitted\",\"messageId\":\"msg-123\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(202, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        GupshupWhatsAppClient client = new GupshupWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        client.send(new WhatsAppMessage("torrent-power", "+919000000000", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/wa/api/v1/msg");
        assertThat(receivedApiKey.get()).isEqualTo("gs-key-123");
        String decodedBody = URLDecoder.decode(receivedBody.get(), StandardCharsets.UTF_8);
        assertThat(decodedBody)
                .contains("channel=whatsapp")
                .contains("source=919999999999")
                .contains("destination=+919000000000")
                .contains("src.name=HolosBank")
                .contains("\"type\":\"text\"")
                .contains("\"text\":\"Your OTP is 123456\"");
    }

    @Test
    void sendThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"invalid source\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        GupshupWhatsAppClient client = new GupshupWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        assertThatThrownBy(() -> client.send(new WhatsAppMessage("torrent-power", "+919000000000", "Hello")))
                .isInstanceOf(WhatsAppApiException.class)
                .hasMessageContaining("invalid source");
    }

    @Test
    void translatesTemplateMediaButtonsAndListsIntoProviderPayloads() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(URLDecoder.decode(readBody(exchange.getRequestBody()), StandardCharsets.UTF_8));
            byte[] payload = "{\"status\":\"submitted\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(202, payload.length);
            try (OutputStream out = exchange.getResponseBody()) { out.write(payload); }
        });
        server.start();
        resolveBaseUrl();
        GupshupWhatsAppClient client = new GupshupWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        client.send(WhatsAppMessage.template("tenant", "+919000000000", "holos_otp", "en",
                Map.of("code", "654321"), "Your code is 654321"));
        assertThat(receivedBody.get()).contains("\"type\":\"template\"").contains("holos_otp").contains("654321");

        client.send(WhatsAppMessage.media("tenant", "+919000000000", "Your statement", "https://cdn.example/statement.pdf", "application/pdf"));
        assertThat(receivedBody.get()).contains("\"type\":\"document\"").contains("statement.pdf");

        client.send(WhatsAppMessage.buttons("tenant", "+919000000000", "Choose one", List.of(new WhatsAppButton("yes", "Yes"))));
        assertThat(receivedBody.get()).contains("\"type\":\"quick_reply\"").contains("Yes");

        client.send(WhatsAppMessage.list("tenant", "+919000000000", "Choose a plan", List.of(
                new WhatsAppListSection("Plans", List.of(new WhatsAppListItem("basic", "Basic", "For small teams"))))));
        assertThat(receivedBody.get()).contains("\"type\":\"list\"").contains("For small teams");
    }

    private GupshupProperties properties() {
        GupshupProperties properties = new GupshupProperties();
        properties.setApiKey("gs-key-123");
        properties.setSourceNumber("919999999999");
        properties.setAppName("HolosBank");
        return properties;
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
