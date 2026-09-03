package com.holos.provider.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class McpTransportTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final McpEndpointPolicy policy = new McpEndpointPolicy();
    private final McpTransport transport = new McpTransport(mapper, policy);
    private final OkHttpClient client = new OkHttpClient.Builder().followRedirects(false)
            .followSslRedirects(false).retryOnConnectionFailure(false).build();
    private HttpServer server;
    private java.util.concurrent.ExecutorService executor;
    private URI uri;
    private final ObjectNode message = mapper.createObjectNode().put("jsonrpc", "2.0").put("id", "1").put("method", "tools/list");

    @BeforeEach void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        server.start();
        uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/mcp");
    }
    @AfterEach void stop() { server.stop(0); executor.shutdownNow(); }

    @Test void realPostHasMcpHeadersAndParsesJson() {
        server.createContext("/mcp", exchange -> {
            assertThat(exchange.getRequestMethod()).isEqualTo("POST");
            assertThat(exchange.getRequestHeaders().getFirst("Accept")).isEqualTo("application/json, text/event-stream");
            assertThat(exchange.getRequestHeaders().getFirst("Authorization")).isEqualTo("Bearer test-secret");
            assertThat(exchange.getRequestHeaders().getFirst("Mcp-Session-Id")).isEqualTo("session-one");
            assertThat(exchange.getRequestHeaders().getFirst("MCP-Protocol-Version")).isEqualTo("2025-11-25");
            assertThat(mapper.readTree(exchange.getRequestBody()).path("method").asText()).isEqualTo("tools/list");
            byte[] body = "{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"result\":{\"tools\":[]}}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        var reply = transport.exchangeRaw(uri, "test-secret", "session-one", "2025-11-25", message, Duration.ofSeconds(2), client);
        assertThat(reply.result().path("tools").isArray()).isTrue();
    }

    @Test void sseSupportsCommentsNotificationsCrLfAndMultilineDataWithoutWaitingForClose() {
        server.createContext("/mcp", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write((": keepalive\r\nid: priming\r\ndata:\r\n\r\n"
                    + "data: {\"jsonrpc\":\"2.0\",\"method\":\"notifications/message\"}\r\n\r\n"
                    + "data: {\"jsonrpc\":\"2.0\",\"id\":\"1\",\r\ndata: \"result\":{\"tools\":[]}}\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8));
            exchange.getResponseBody().flush();
            try { Thread.sleep(1000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            exchange.close();
        });
        long start = System.nanoTime();
        assertThat(raw().result().path("tools").isArray()).isTrue();
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(900));
    }

    @Test void redirectsNeverReachTarget() {
        AtomicInteger redirected = new AtomicInteger();
        server.createContext("/target", exchange -> { redirected.incrementAndGet(); exchange.sendResponseHeaders(200, -1); exchange.close(); });
        server.createContext("/mcp", exchange -> {
            exchange.getResponseHeaders().set("Location", "/target");
            exchange.sendResponseHeaders(302, -1); exchange.close();
        });
        assertThatThrownBy(this::raw).hasMessage("REDIRECT_REFUSED");
        assertThat(redirected).hasValue(0);
    }

    @Test void boundedResponseAndRequestBodies() {
        respond("application/json", "x".repeat(McpTransport.MAX_BODY + 1));
        assertThatThrownBy(this::raw).hasMessage("RESPONSE_TOO_LARGE");
        message.put("huge", "x".repeat(65536));
        assertThatThrownBy(this::raw).hasMessage("REQUEST_TOO_LARGE");
    }

    @Test void chunkedBodyCannotEvadeLimit() {
        server.createContext("/mcp", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, 0);
            try { exchange.getResponseBody().write((":" + "x".repeat(McpTransport.MAX_BODY + 1)).getBytes(StandardCharsets.UTF_8)); }
            finally { exchange.close(); }
        });
        assertThatThrownBy(this::raw).hasMessage("RESPONSE_TOO_LARGE");
    }

    @Test void wrongIdAndSensitiveRemoteErrorAreNotExposed() {
        respond("application/json", "{\"jsonrpc\":\"2.0\",\"id\":\"other\",\"result\":{}}");
        assertThatThrownBy(this::raw).hasMessage("INVALID_JSON_RPC");
        server.removeContext("/mcp");
        respond("application/json", "{\"jsonrpc\":\"2.0\",\"id\":\"1\",\"error\":{\"message\":\"Bearer leaked-secret\"}}");
        assertThatThrownBy(this::raw).hasMessage("REMOTE_RPC_ERROR");
    }

    @Test void serverRequestsAreNotExecuted() {
        respond("text/event-stream", "data: {\"jsonrpc\":\"2.0\",\"id\":\"server\",\"method\":\"sampling/createMessage\"}\n\n");
        assertThatThrownBy(this::raw).hasMessage("SERVER_REQUEST_UNSUPPORTED");
    }

    @Test void entireBodyReadHasBoundedTimeout() {
        server.createContext("/mcp", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, 0);
            try { Thread.sleep(1000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            exchange.close();
        });
        assertThatThrownBy(() -> transport.exchangeRaw(uri, null, null, null, message, Duration.ofMillis(100), client))
                .hasMessage("TIMEOUT");
    }

    @Test void productionPathCannotCallLocalStubEvenThoughRawTestPathCan() {
        assertThatThrownBy(() -> transport.exchange(uri.toString(), null, null, null, message, Duration.ofSeconds(1)))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> transport.exchange("https://127.0.0.1/mcp", null, null, null, message, Duration.ofSeconds(1)))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        assertThatThrownBy(() -> policy.resolvePublic("localhost")).isInstanceOf(java.net.UnknownHostException.class);
    }

    @Test void endpointAndAddressGuardsRejectUnsafeDestinations() throws Exception {
        for (String endpoint : new String[]{"file:///tmp/x", "https://user:pass@example.com/mcp", "https://example.com/mcp?token=secret",
                "https://example.com/#fragment", "https://[::1]/mcp", "https://169.254.169.254/mcp", "https://100.64.0.1/mcp"}) {
            assertThatThrownBy(() -> policy.validate(endpoint)).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
        }
        assertThat(McpEndpointPolicy.blocked(InetAddress.getByName("fc00::1"))).isTrue();
        assertThat(McpEndpointPolicy.blocked(InetAddress.getByName("8.8.8.8"))).isFalse();
        assertThat(policy.validate("https://example.com/mcp")).hasHost("example.com");
    }

    private McpTransport.Reply raw() { return transport.exchangeRaw(uri, null, null, null, message, Duration.ofSeconds(2), client); }
    private void respond(String type, String value) {
        server.createContext("/mcp", exchange -> {
            byte[] body = value.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", type);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body); exchange.close();
        });
    }
}
