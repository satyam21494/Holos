package com.holos.voice;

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
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock of {@link TwilioOutboundCallClient} — this
 * is the test that proves the wire contract, the same "real HTTP client over a vendor SDK"
 * discipline {@code HttpClickHouseSinkClient}'s own test already established. Never exercised
 * before this slice added {@code updateCall}: {@code createCall} had no wire-level test at all
 * beforehand, a pre-existing gap closed here alongside the new method rather than left half-tested. */
class HttpTwilioOutboundCallClientTest {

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
    void createCallPostsToTheAccountsCallsEndpointWithBasicAuthAndFormFields() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"sid\":\"CA123\",\"status\":\"queued\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HttpTwilioOutboundCallClient client = new HttpTwilioOutboundCallClient(new ObjectMapper(), baseUrl);

        TwilioOutboundCallResult result = client.createCall(new TwilioOutboundCallCommand(
                "AC123", "secret-token", "+15550001111", "+15550002222",
                "https://example.com/twiml", "https://example.com/status"));

        assertThat(result.callSid()).isEqualTo("CA123");
        assertThat(result.status()).isEqualTo("queued");
        assertThat(receivedPath.get()).isEqualTo("/2010-04-01/Accounts/AC123/Calls.json");
        assertThat(receivedAuth.get()).startsWith("Basic ");
        assertThat(receivedBody.get())
                .contains("To=%2B15550002222")
                .contains("From=%2B15550001111")
                .contains("Url=https%3A%2F%2Fexample.com%2Ftwiml")
                .contains("StatusCallback=https%3A%2F%2Fexample.com%2Fstatus");
    }

    @Test
    void updateCallPostsToTheSpecificCallSidWithTheNewTwimlUrl() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedBody.set(readBody(exchange.getRequestBody()));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        resolveBaseUrl();
        HttpTwilioOutboundCallClient client = new HttpTwilioOutboundCallClient(new ObjectMapper(), baseUrl);

        client.updateCall(new TwilioCallUpdateCommand(
                "AC123", "secret-token", "CAoriginal", "https://example.com/conference/conf-1"));

        assertThat(receivedPath.get()).isEqualTo("/2010-04-01/Accounts/AC123/Calls/CAoriginal.json");
        assertThat(receivedBody.get())
                .isEqualTo("Url=https%3A%2F%2Fexample.com%2Fconference%2Fconf-1&Method=POST");
    }

    @Test
    void updateCallThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"call not in-progress\",\"code\":21220}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HttpTwilioOutboundCallClient client = new HttpTwilioOutboundCallClient(new ObjectMapper(), baseUrl);

        assertThatThrownBy(() -> client.updateCall(
                new TwilioCallUpdateCommand("AC123", "secret-token", "CAoriginal", "https://example.com/conference/conf-1")))
                .isInstanceOf(TwilioApiException.class)
                .hasMessageContaining("call not in-progress")
                .hasMessageContaining("21220");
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
