package com.holos.telephony;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.config.AgentProperties;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same "test the wire contract"
 * discipline {@code HttpTwilioOutboundCallClientTest} already established for the sibling
 * provider client. */
class HttpExotelPhoneNumberClientTest {

    private HttpServer server;
    private AgentProperties properties;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        properties = new AgentProperties();
        AgentProperties.Exotel exotel = properties.getVoice().getExotel();
        exotel.setApiKey("test-key");
        exotel.setApiToken("test-token");
        exotel.setAccountSid("exo123");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void searchAvailableParsesEveryNumberInTheResponse() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath() + "?" + exchange.getRequestURI().getRawQuery());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] payload = """
                    {"available_phone_numbers":[
                      {"phone_number":"+911600123456","friendly_name":"1600123456"},
                      {"phone_number":"+911600654321","friendly_name":"1600654321"}
                    ]}""".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        HttpExotelPhoneNumberClient client = new HttpExotelPhoneNumberClient(
                new ObjectMapper(), properties, "http://127.0.0.1:" + server.getAddress().getPort());

        List<ExotelAvailableNumber> numbers = client.searchAvailable("1600");

        assertThat(numbers).hasSize(2);
        assertThat(numbers.get(0).phoneNumber()).isEqualTo("+911600123456");
        assertThat(receivedPath.get())
                .isEqualTo("/v2_beta/Accounts/exo123/AvailablePhoneNumbers/IN/Landline?Contains=1600");
        assertThat(receivedAuth.get()).startsWith("Basic ");
    }

    @Test
    void purchasePostsTheChosenNumberAndReturnsTheProviderReference() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            byte[] requestBytes = exchange.getRequestBody().readAllBytes();
            receivedBody.set(new String(requestBytes, StandardCharsets.UTF_8));
            byte[] payload = """
                    {"sid":"PN123","phone_number":"+911600123456","friendly_name":"acme-bank OTP line"}"""
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        HttpExotelPhoneNumberClient client = new HttpExotelPhoneNumberClient(
                new ObjectMapper(), properties, "http://127.0.0.1:" + server.getAddress().getPort());

        ExotelPurchasedNumber purchased = client.purchase("+911600123456", "acme-bank OTP line");

        assertThat(purchased.sid()).isEqualTo("PN123");
        assertThat(purchased.phoneNumber()).isEqualTo("+911600123456");
        assertThat(receivedPath.get()).isEqualTo("/v2_beta/Accounts/exo123/IncomingPhoneNumbers");
        assertThat(receivedBody.get()).contains("PhoneNumber=%2B911600123456");
    }

    @Test
    void aNonSuccessStatusThrowsExotelApiExceptionInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"number no longer available\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        HttpExotelPhoneNumberClient client = new HttpExotelPhoneNumberClient(
                new ObjectMapper(), properties, "http://127.0.0.1:" + server.getAddress().getPort());

        assertThatThrownBy(() -> client.purchase("+911600123456", "x"))
                .isInstanceOf(ExotelApiException.class)
                .hasMessageContaining("number no longer available");
    }
}
