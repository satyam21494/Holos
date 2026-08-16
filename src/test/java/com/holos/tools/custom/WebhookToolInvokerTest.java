package com.holos.tools.custom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Same test-layering discipline as {@code SafeUrlFetcherTest}: address validation is refused for a
 * local stub server by design (it is bound to loopback), so HTTP mechanics are exercised through the
 * package-private {@code invokeRaw} bypass, and one end-to-end test proves the public {@code invoke}
 * path genuinely refuses a loopback address.
 */
class WebhookToolInvokerTest {

    private HttpServer server;
    private WebhookToolInvoker invoker;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        invoker = new WebhookToolInvoker(HttpClient.newHttpClient());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void invokeRawPostsTheBodyAndReturnsTheStatusAndResponseBody() {
        StringBuilder receivedBody = new StringBuilder();
        server.createContext("/hook", exchange -> {
            receivedBody.append(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();

        WebhookToolResult result = invoker.invokeRaw(
                uriFor("/hook"), "{\"digits\":\"1234\"}", Duration.ofSeconds(5), HttpClient.newHttpClient());

        assertThat(result.statusCode()).isEqualTo(200);
        assertThat(result.body()).contains("\"ok\":true");
        assertThat(receivedBody.toString()).isEqualTo("{\"digits\":\"1234\"}");
    }

    @Test
    void invokeRawSurfacesANonSuccessStatusAsDataRatherThanThrowing() {
        server.createContext("/hook", exchange -> {
            byte[] payload = "not found".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();

        WebhookToolResult result = invoker.invokeRaw(
                uriFor("/hook"), "{}", Duration.ofSeconds(5), HttpClient.newHttpClient());

        assertThat(result.statusCode()).isEqualTo(404);
        assertThat(result.successful()).isFalse();
    }

    @Test
    void invokeRawRefusesARedirectRatherThanFollowingIt() {
        server.createContext("/hook", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://example.com/elsewhere");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();

        assertThatThrownBy(() -> invoker.invokeRaw(
                uriFor("/hook"), "{}", Duration.ofSeconds(5), HttpClient.newHttpClient()))
                .isInstanceOf(WebhookInvocationException.class)
                .hasMessageContaining("Redirects are not followed");
    }

    @Test
    void thePublicInvokePathRefusesALoopbackAddress() {
        assertThatThrownBy(() -> invoker.invoke(
                "http://127.0.0.1:" + server.getAddress().getPort() + "/hook", "{}", Duration.ofSeconds(5)))
                .isInstanceOf(WebhookInvocationException.class)
                .hasMessageContaining("Refusing to call");
    }

    @Test
    void nonHttpSchemesAreRejected() {
        assertThatThrownBy(() -> invoker.invoke("ftp://example.com/hook", "{}", Duration.ofSeconds(5)))
                .isInstanceOf(WebhookInvocationException.class)
                .hasMessageContaining("http/https");
    }

    private URI uriFor(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private String readBody(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        in.transferTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }
}
