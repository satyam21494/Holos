package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** {@link RazorpayClient#listPayments} against a real local {@code HttpServer} -- proves the
 * from/to/count/skip query parameters are sent correctly and that pagination genuinely follows
 * Razorpay's own "a page shorter than count means no more pages" signal, not a guessed one. */
class RazorpayClientListPaymentsTest {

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
        properties.setKeyId("rzp_test_list_key");
        properties.setKeySecret("rzp_test_list_secret");
        return new RazorpayClient(objectMapper, properties, baseUrl);
    }

    @Test
    void sendsFromToAndCountAsRealQueryParametersOnASinglePage() throws Exception {
        Instant from = Instant.parse("2026-08-01T00:00:00Z");
        Instant to = Instant.parse("2026-08-08T00:00:00Z");
        java.util.concurrent.atomic.AtomicReference<String> receivedQuery = new java.util.concurrent.atomic.AtomicReference<>();
        server.createContext("/v1/payments", exchange -> {
            receivedQuery.set(exchange.getRequestURI().getQuery());
            respond(exchange, 200, singlePagePayload(0));
        });

        List<RazorpayPaymentRecord> results = newClient().listPayments(from, to);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).paymentId()).isEqualTo("pay_0");
        assertThat(results.get(0).amountPaise()).isEqualTo(50000L);
        assertThat(results.get(0).status()).isEqualTo("captured");
        assertThat(results.get(0).amountRefundedPaise()).isEqualTo(0L);
        assertThat(receivedQuery.get()).contains("from=" + from.getEpochSecond())
                .contains("to=" + to.getEpochSecond())
                .contains("count=100")
                .contains("skip=0");
    }

    @Test
    void paginatesUntilAPageComesBackShorterThanCount() throws Exception {
        AtomicInteger requestCount = new AtomicInteger(0);
        server.createContext("/v1/payments", exchange -> {
            requestCount.incrementAndGet();
            String query = exchange.getRequestURI().getQuery();
            int skip = Integer.parseInt(extractParam(query, "skip"));
            if (skip == 0) {
                respond(exchange, 200, fullPagePayload()); // exactly 100 items -- there must be more
            } else {
                respond(exchange, 200, singlePagePayload(100)); // 1 item -- the real "no more pages" signal
            }
        });

        List<RazorpayPaymentRecord> results = newClient().listPayments(Instant.EPOCH, Instant.now());

        assertThat(requestCount.get()).isEqualTo(2);
        assertThat(results).hasSize(101);
    }

    @Test
    void refusesToReportTruncatedHistoryAsComplete() {
        server.createContext("/v1/payments", exchange -> respond(exchange, 200, fullPagePayload()));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> newClient().listPayments(Instant.EPOCH, Instant.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shorter date window");
    }

    @Test
    void nullOrderAndInvoiceIdsAreHandledWithoutError() throws Exception {
        server.createContext("/v1/payments", exchange -> respond(exchange, 200,
                "{\"entity\":\"collection\",\"count\":1,\"items\":[{\"id\":\"pay_bare\",\"entity\":\"payment\","
                        + "\"amount\":10000,\"currency\":\"INR\",\"status\":\"captured\",\"method\":\"upi\","
                        + "\"order_id\":null,\"invoice_id\":null,\"amount_refunded\":0,\"created_at\":1735689600}]}"));

        List<RazorpayPaymentRecord> results = newClient().listPayments(Instant.EPOCH, Instant.now());

        assertThat(results).hasSize(1);
        assertThat(results.get(0).orderId()).isNull();
        assertThat(results.get(0).invoiceId()).isNull();
    }

    private static String singlePagePayload(int index) {
        return "{\"entity\":\"collection\",\"count\":1,\"items\":[" + paymentJson(index) + "]}";
    }

    private static String fullPagePayload() {
        String items = IntStream.range(0, 100).mapToObj(RazorpayClientListPaymentsTest::paymentJson)
                .collect(Collectors.joining(","));
        return "{\"entity\":\"collection\",\"count\":100,\"items\":[" + items + "]}";
    }

    private static String paymentJson(int index) {
        return "{\"id\":\"pay_" + index + "\",\"entity\":\"payment\",\"amount\":50000,\"currency\":\"INR\","
                + "\"status\":\"captured\",\"method\":\"card\",\"order_id\":\"order_" + index + "\","
                + "\"invoice_id\":null,\"amount_refunded\":0,\"created_at\":1735689600}";
    }

    private static String extractParam(String query, String name) {
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts[0].equals(name)) {
                return URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
            }
        }
        throw new IllegalArgumentException("No such query param: " + name);
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }
}
