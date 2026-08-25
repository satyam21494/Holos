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

class HttpPlivoPhoneNumberClientTest {
    private HttpServer server;
    private String baseUrl;

    @BeforeEach void start() throws IOException { server = HttpServer.create(new InetSocketAddress(0), 0); }
    @AfterEach void stop() { server.stop(0); }

    @Test
    void searchesAndPurchasesUsingThePlivoNumberContract() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        server.createContext("/", exchange -> {
            path.set(exchange.getRequestURI().toString()); method.set(exchange.getRequestMethod());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = method.get().equals("GET")
                    ? "{\"objects\":[{\"number\":\"+14155550100\",\"type\":\"local\",\"country_iso\":\"US\",\"city\":\"San Francisco\",\"services\":[\"voice\",\"sms\"]}]}".getBytes(StandardCharsets.UTF_8)
                    : "{\"message\":\"number purchased\",\"number\":\"+14155550100\",\"alias\":\"demo\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length); exchange.getResponseBody().write(response); exchange.close();
        });
        server.start(); baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        HttpPlivoPhoneNumberClient client = new HttpPlivoPhoneNumberClient(new ObjectMapper(), baseUrl);
        PlivoCredentials credentials = new PlivoCredentials("MA123", "secret");

        var results = client.search(credentials, new PlivoNumberSearchRequest("US", PlivoNumberType.LOCAL,
                "510", null, null, "CA", "San Francisco", "voice", 10, 0));
        var purchased = client.purchase(credentials, "+14155550100", "demo", "app-1");

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().number()).isEqualTo("+14155550100");
        assertThat(path.get()).contains("/v1/Account/MA123/PhoneNumber/");
        assertThat(method.get()).isEqualTo("POST");
        assertThat(body.get()).contains("\"alias\":\"demo\"").contains("\"app_id\":\"app-1\"");
        assertThat(purchased.providerReference()).isEqualTo("+14155550100");
    }

    @Test
    void releasesThePurchasedNumberThroughTheNumberResource() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> method = new AtomicReference<>();
        server.createContext("/", exchange -> { path.set(exchange.getRequestURI().getRawPath()); method.set(exchange.getRequestMethod()); exchange.sendResponseHeaders(204, -1); exchange.close(); });
        server.start(); baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        new HttpPlivoPhoneNumberClient(new ObjectMapper(), baseUrl).release(new PlivoCredentials("MA123", "secret"), "+14155550100");
        assertThat(method.get()).isEqualTo("DELETE");
        assertThat(path.get()).isEqualTo("/v1/Account/MA123/Number/%2B14155550100/");
    }
}
