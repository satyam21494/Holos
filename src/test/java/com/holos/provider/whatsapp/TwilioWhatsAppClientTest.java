package com.holos.provider.whatsapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline {@code TwilioSmsClientTest} already established. */
class TwilioWhatsAppClientTest {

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
    void sendPostsToTheAccountsMessagesEndpointWithWhatsappPrefixedAddresses() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"sid\":\"MM123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TwilioWhatsAppClient client = new TwilioWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        client.send(new WhatsAppMessage("acme-global", "+15550002222", "Your OTP is 123456"));

        assertThat(receivedPath.get()).isEqualTo("/2010-04-01/Accounts/AC123/Messages.json");
        assertThat(receivedAuth.get()).startsWith("Basic ");
        assertThat(receivedBody.get())
                .contains("To=whatsapp%3A%2B15550002222")
                .contains("From=whatsapp%3A%2B15550009999")
                .contains("Body=Your+OTP+is+123456");
    }

    @Test
    void sendThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"invalid whatsapp destination\",\"code\":63003}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        TwilioWhatsAppClient client = new TwilioWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        assertThatThrownBy(() -> client.send(new WhatsAppMessage("acme-global", "+15550002222", "Hello")))
                .isInstanceOf(WhatsAppApiException.class)
                .hasMessageContaining("invalid whatsapp destination")
                .hasMessageContaining("63003");
    }

    @Test
    void sendsMediaAndApprovedContentTemplateFieldsWithoutFlatteningPayloads() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"sid\":\"MM123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) { out.write(payload); }
        });
        server.start();
        resolveBaseUrl();
        TwilioWhatsAppClient client = new TwilioWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        client.send(WhatsAppMessage.media("tenant", "+15550002222", "Statement", "https://cdn.example/statement.pdf", "application/pdf"));
        assertThat(receivedBody.get()).contains("MediaUrl=https%3A%2F%2Fcdn.example%2Fstatement.pdf").contains("Body=Statement");

        client.send(WhatsAppMessage.template("tenant", "+15550002222", "HX123", "en",
                java.util.Map.of("1", "654321"), "Your code is 654321"));
        assertThat(receivedBody.get()).contains("ContentSid=HX123").contains("ContentVariables=");
        assertThat(receivedBody.get()).doesNotContain("Body=Your+code");
    }

    @Test
    void sendsAButtonsMessageAsAContentTemplateWhenOneIsSupplied() throws Exception {
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"sid\":\"MM123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) { out.write(payload); }
        });
        server.start();
        resolveBaseUrl();
        TwilioWhatsAppClient client = new TwilioWhatsAppClient(new ObjectMapper(), properties(), baseUrl);

        client.send(WhatsAppMessage.buttons("tenant", "+15550002222", "Pick one",
                java.util.List.of(new WhatsAppButton("yes", "Yes")), "HXconfirm", java.util.Map.of("1", "Acme Bank")));

        assertThat(receivedBody.get()).contains("ContentSid=HXconfirm").contains("ContentVariables=");
    }

    @Test
    void sendingAButtonsOrListMessageWithNoTemplateFailsWithAnActionableError() {
        TwilioWhatsAppClient client = new TwilioWhatsAppClient(new ObjectMapper(), properties(), "http://127.0.0.1:1");

        assertThatThrownBy(() -> client.send(WhatsAppMessage.buttons(
                "tenant", "+15550002222", "Pick one", java.util.List.of(new WhatsAppButton("yes", "Yes")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pre-approved Content Template");

        assertThatThrownBy(() -> client.send(WhatsAppMessage.list(
                "tenant", "+15550002222", "Pick one",
                java.util.List.of(new WhatsAppListSection("Options",
                        java.util.List.of(new WhatsAppListItem("a", "A", null)))))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pre-approved Content Template");
    }

    private AgentProperties properties() {
        AgentProperties properties = new AgentProperties();
        AgentProperties.Twilio twilio = properties.getVoice().getTwilio();
        twilio.setAccountSid("AC123");
        twilio.setAuthToken("secret-token");
        twilio.setWhatsappFromNumber("+15550009999");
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
