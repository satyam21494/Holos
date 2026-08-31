package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link RazorpayClient}'s retry-with-backoff and {@link RazorpayCircuitBreaker} behavior --
 * against a real local {@code HttpServer} that's deliberately flaky, the only way to genuinely
 * exercise "recovers from a transient failure" and "stops hammering a provider that's down"
 * rather than assuming the retry loop works from reading it. */
class RazorpayClientRetryAndCircuitBreakerTest {

    private HttpServer server;
    private String baseUrl;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private RazorpayClient newClient() {
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_retry_key");
        properties.setKeySecret("rzp_test_retry_secret");
        return new RazorpayClient(objectMapper, properties, baseUrl);
    }

    @Test
    void recoversFromTwoTransient500sAndSucceedsOnTheThirdAttempt() throws Exception {
        AtomicInteger requestCount = new AtomicInteger(0);
        server.createContext("/v1/orders", exchange -> {
            if (requestCount.incrementAndGet() <= 2) {
                respond(exchange, 500, "{\"error\":{\"description\":\"temporary\"}}");
            } else {
                respond(exchange, 200, "{\"id\":\"order_recovered\",\"amount\":10000,\"currency\":\"INR\"}");
            }
        });

        RazorpayOrderResult result = newClient().createOrder(10000L, "INR", "receipt_retry");

        assertThat(result.orderId()).isEqualTo("order_recovered");
        assertThat(requestCount.get()).isEqualTo(3);
    }

    @Test
    void exhaustsAllThreeAttemptsAndThrowsWhenEveryResponseIs500() throws Exception {
        AtomicInteger requestCount = new AtomicInteger(0);
        server.createContext("/v1/orders", exchange -> {
            requestCount.incrementAndGet();
            respond(exchange, 500, "{\"error\":{\"description\":\"still down\"}}");
        });

        RazorpayClient client = newClient();

        assertThatThrownBy(() -> client.createOrder(10000L, "INR", "receipt_fail"))
                .isInstanceOf(RazorpayApiException.class)
                .satisfies(ex -> assertThat(((RazorpayApiException) ex).getStatusCode()).isEqualTo(500));
        assertThat(requestCount.get()).isEqualTo(3);
    }

    @Test
    void aFourHundredResponseIsNeverRetried() throws Exception {
        AtomicInteger requestCount = new AtomicInteger(0);
        server.createContext("/v1/orders", exchange -> {
            requestCount.incrementAndGet();
            respond(exchange, 400, "{\"error\":{\"description\":\"bad amount\"}}");
        });

        RazorpayClient client = newClient();

        assertThatThrownBy(() -> client.createOrder(10000L, "INR", "receipt_bad"))
                .isInstanceOf(RazorpayApiException.class);
        assertThat(requestCount.get()).isEqualTo(1);
    }

    @Test
    void theCircuitOpensAfterFiveConsecutiveFailuresAndShortCircuitsFurtherCalls() throws Exception {
        AtomicInteger requestCount = new AtomicInteger(0);
        server.createContext("/v1/orders", exchange -> {
            requestCount.incrementAndGet();
            respond(exchange, 500, "{\"error\":{\"description\":\"down\"}}");
        });
        RazorpayClient client = newClient();

        // Two independent calls, 3 attempts each = 6 real requests -- already past the 5-failure
        // threshold partway through the second call, so the circuit should be open before the
        // second call's own attempts even finish.
        assertThatThrownBy(() -> client.createOrder(10000L, "INR", "r1")).isInstanceOf(RazorpayApiException.class);
        assertThatThrownBy(() -> client.createOrder(10000L, "INR", "r2")).isInstanceOf(RazorpayApiException.class);

        int requestsSoFar = requestCount.get();
        assertThatThrownBy(() -> client.createOrder(10000L, "INR", "r3"))
                .isInstanceOf(RazorpayApiException.class)
                .satisfies(ex -> assertThat(((RazorpayApiException) ex).getStatusCode()).isEqualTo(503))
                .hasMessageContaining("circuit breaker open");
        // The circuit-open call made no real HTTP request at all.
        assertThat(requestCount.get()).isEqualTo(requestsSoFar);
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }
}
