package com.holos.provider.plivo;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HttpPlivoSipClientTest {
    private HttpServer server;
    private String baseUrl;
    @BeforeEach void start() throws IOException { server = HttpServer.create(new InetSocketAddress(0), 0); }
    @AfterEach void stop() { server.stop(0); }

    @Test
    void createsAnInboundTrunkWithAclDigestCredentialsAndFallbackUri() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().getPath()); body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{\"trunk_uuid\":\"trunk-1\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, response.length); exchange.getResponseBody().write(response); exchange.close();
        });
        server.start(); baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        var result = new HttpPlivoSipClient(new ObjectMapper(), baseUrl).createTrunk(new PlivoCredentials("MA123", "secret"),
                new CreatePlivoTrunkRequest("inbound", PlivoTrunkDirection.INBOUND, "active", true,
                        "acl-1", "cred-1", "uri-1", "uri-fallback"));
        assertThat(path.get()).isEqualTo("/v1/Account/MA123/Zentrunk/Trunk/");
        assertThat(body.get()).contains("\"trunk_direction\":\"inbound\"")
                .contains("\"ipacl_uuid\":\"acl-1\"")
                .contains("\"credential_uuid\":\"cred-1\"")
                .contains("\"fallback_uri_uuid\":\"uri-fallback\"");
        assertThat(result.path("trunk_uuid").asText()).isEqualTo("trunk-1");
    }
}
