package com.holos.provider.telephony;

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
 * reimplementation" discipline every other HTTP client in this codebase already follows. */
class HttpTwilioSubaccountClientTest {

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
    void createSubaccountPostsToTheAccountsEndpointAuthenticatedAsThePlatformMasterAccount() throws Exception {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedBody.set(readBody(exchange.getRequestBody()));
            byte[] payload = ("{\"sid\":\"ACnewsubaccount\",\"auth_token\":\"newsecrettoken\","
                    + "\"friendly_name\":\"acme-utilities-demo\"}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HttpTwilioSubaccountClient client = new HttpTwilioSubaccountClient(new ObjectMapper(), masterProperties(), baseUrl);

        TwilioSubaccount subaccount = client.createSubaccount("acme-utilities-demo");

        assertThat(subaccount.sid()).isEqualTo("ACnewsubaccount");
        assertThat(subaccount.authToken()).isEqualTo("newsecrettoken");
        assertThat(subaccount.friendlyName()).isEqualTo("acme-utilities-demo");
        assertThat(receivedPath.get()).isEqualTo("/2010-04-01/Accounts.json");
        assertThat(receivedAuth.get()).startsWith("Basic ");
        assertThat(receivedBody.get()).isEqualTo("FriendlyName=acme-utilities-demo");
    }

    @Test
    void createSubaccountThrowsOnANonSuccessStatusInsteadOfSilentlyFailing() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"message\":\"Authenticate\",\"code\":20003}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(401, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        HttpTwilioSubaccountClient client = new HttpTwilioSubaccountClient(new ObjectMapper(), masterProperties(), baseUrl);

        assertThatThrownBy(() -> client.createSubaccount("acme-utilities-demo"))
                .isInstanceOf(TelephonySubaccountApiException.class)
                .hasMessageContaining("Authenticate")
                .hasMessageContaining("20003");
    }

    private AgentProperties masterProperties() {
        AgentProperties properties = new AgentProperties();
        properties.getVoice().getTwilio().setAccountSid("ACmasteraccount");
        properties.getVoice().getTwilio().setAuthToken("master-secret");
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
