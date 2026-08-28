package com.holos.provider.whatsapp;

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
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract, not a
 * reimplementation" discipline every other HTTP client in this codebase follows. */
class MetaWhatsAppCloudApiClientTest {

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

    private MetaWhatsAppCloudApiClient client() {
        MetaWhatsAppCloudApiProperties properties = new MetaWhatsAppCloudApiProperties();
        properties.setAccessToken("test-token");
        properties.setPhoneNumberId("123456");
        properties.setApiVersion("v20.0");
        return new MetaWhatsAppCloudApiClient(objectMapper, properties, baseUrl);
    }

    private void respond(int status, String body, AtomicReference<String> capturedPath,
                          AtomicReference<String> capturedAuth, AtomicReference<String> capturedBody) {
        server.createContext("/", exchange -> {
            if (capturedPath != null) capturedPath.set(exchange.getRequestURI().getPath());
            if (capturedAuth != null) capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            if (capturedBody != null) capturedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Test
    void sendsATextMessageToThePhoneNumberIdEndpointWithABearerToken() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        respond(200, "{\"messaging_product\":\"whatsapp\",\"messages\":[{\"id\":\"wamid.ABC123\"}]}", path, auth, body);

        WhatsAppSendResult result = client().sendWithResult(
                WhatsAppMessage.text("tenant", "+15550002222", "Your OTP is 123456"));

        assertThat(path.get()).isEqualTo("/v20.0/123456/messages");
        assertThat(auth.get()).isEqualTo("Bearer test-token");
        assertThat(result.providerMessageId()).isEqualTo("wamid.ABC123");

        JsonNode sent = objectMapper.readTree(body.get());
        assertThat(sent.path("messaging_product").asText()).isEqualTo("whatsapp");
        assertThat(sent.path("to").asText()).isEqualTo("+15550002222");
        assertThat(sent.path("type").asText()).isEqualTo("text");
        assertThat(sent.path("text").path("body").asText()).isEqualTo("Your OTP is 123456");
    }

    @Test
    void sendsMediaWithACaptionUsingTheMimeTypeToPickTheEnvelope() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        respond(200, "{\"messages\":[{\"id\":\"wamid.MEDIA1\"}]}", null, null, body);

        client().send(WhatsAppMessage.media("tenant", "+15550002222", "Statement", "https://cdn.example/statement.pdf", "application/pdf"));

        JsonNode sent = objectMapper.readTree(body.get());
        assertThat(sent.path("type").asText()).isEqualTo("document");
        assertThat(sent.path("document").path("link").asText()).isEqualTo("https://cdn.example/statement.pdf");
        assertThat(sent.path("document").path("caption").asText()).isEqualTo("Statement");
    }

    @Test
    void sendsATemplateWithPositionalBodyParameters() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        respond(200, "{\"messages\":[{\"id\":\"wamid.TPL1\"}]}", null, null, body);

        client().send(WhatsAppMessage.template("tenant", "+15550002222", "otp_alert", "en_US",
                Map.of("1", "654321"), "Your code is 654321"));

        JsonNode sent = objectMapper.readTree(body.get());
        assertThat(sent.path("type").asText()).isEqualTo("template");
        assertThat(sent.path("template").path("name").asText()).isEqualTo("otp_alert");
        assertThat(sent.path("template").path("language").path("code").asText()).isEqualTo("en_US");
        JsonNode parameters = sent.path("template").path("components").get(0).path("parameters");
        assertThat(parameters.get(0).path("text").asText()).isEqualTo("654321");
    }

    /** The point of going direct: buttons/lists work ad hoc, no Content-API-style template
     * required — unlike TwilioWhatsAppClient, which cannot send these at all without one. */
    @Test
    void sendsButtonsAdHocWithNoTemplateRequired() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        respond(200, "{\"messages\":[{\"id\":\"wamid.BTN1\"}]}", null, null, body);

        client().send(WhatsAppMessage.buttons("tenant", "+15550002222", "Pick one",
                List.of(new WhatsAppButton("yes", "Yes"), new WhatsAppButton("no", "No"))));

        JsonNode sent = objectMapper.readTree(body.get());
        assertThat(sent.path("type").asText()).isEqualTo("interactive");
        assertThat(sent.path("interactive").path("type").asText()).isEqualTo("button");
        JsonNode buttons = sent.path("interactive").path("action").path("buttons");
        assertThat(buttons).hasSize(2);
        assertThat(buttons.get(0).path("reply").path("id").asText()).isEqualTo("yes");
        assertThat(buttons.get(0).path("reply").path("title").asText()).isEqualTo("Yes");
    }

    @Test
    void sendsAListWithSectionsAndRows() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        respond(200, "{\"messages\":[{\"id\":\"wamid.LIST1\"}]}", null, null, body);

        client().send(WhatsAppMessage.list("tenant", "+15550002222", "Choose a branch",
                List.of(new WhatsAppListSection("Nearby", List.of(
                        new WhatsAppListItem("br-1", "MG Road", "0.5 km away"))))));

        JsonNode sent = objectMapper.readTree(body.get());
        assertThat(sent.path("interactive").path("type").asText()).isEqualTo("list");
        JsonNode row = sent.path("interactive").path("action").path("sections").get(0).path("rows").get(0);
        assertThat(row.path("id").asText()).isEqualTo("br-1");
        assertThat(row.path("description").asText()).isEqualTo("0.5 km away");
    }

    @Test
    void sendThrowsOnANonSuccessStatusWithMetasOwnErrorMessage() throws Exception {
        respond(400, "{\"error\":{\"message\":\"(#131009) Parameter value is not valid\",\"code\":131009}}",
                null, null, null);

        assertThatThrownBy(() -> client().send(WhatsAppMessage.text("tenant", "+15550002222", "Hello")))
                .isInstanceOf(WhatsAppApiException.class)
                .hasMessageContaining("Parameter value is not valid")
                .hasMessageContaining("131009");
    }

    @Test
    void missingPhoneNumberIdFailsClosedBeforeAnyHttpCall() {
        MetaWhatsAppCloudApiProperties properties = new MetaWhatsAppCloudApiProperties();
        properties.setAccessToken("test-token");
        MetaWhatsAppCloudApiClient client = new MetaWhatsAppCloudApiClient(objectMapper, properties, "http://127.0.0.1:1");

        assertThatThrownBy(() -> client.send(WhatsAppMessage.text("tenant", "+15550002222", "Hello")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("phoneNumberId");
    }

    private String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}
