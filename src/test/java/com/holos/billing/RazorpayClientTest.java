package com.holos.billing;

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
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Against a real local {@code HttpServer}, not a mock — the same wire-contract discipline every
 * other HTTP client in this codebase already follows. */
class RazorpayClientTest {

    private HttpServer server;
    private String baseUrl;
    private final List<String> receivedPaths = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final List<String> receivedBodies = new java.util.concurrent.CopyOnWriteArrayList<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void createCustomerSendsBasicAuthAndReturnsTheCustomerId() throws Exception {
        AtomicReference<String> receivedAuth = new AtomicReference<>();
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            receivedBodies.add(readBody(exchange.getRequestBody()));
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] payload = "{\"id\":\"cust_live1\",\"entity\":\"customer\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_key");
        properties.setKeySecret("rzp_test_secret");
        RazorpayClient client = new RazorpayClient(objectMapper, properties, baseUrl);

        String customerId = client.createCustomer("Acme Co", "owner@acme.example", "+919000000000");

        assertThat(customerId).isEqualTo("cust_live1");
        assertThat(receivedPaths).containsExactly("/v1/customers");
        String expectedAuth = "Basic " + Base64.getEncoder().encodeToString("rzp_test_key:rzp_test_secret".getBytes(StandardCharsets.UTF_8));
        assertThat(receivedAuth.get()).isEqualTo(expectedAuth);
        assertThat(receivedBodies.get(0))
                .contains("\"name\":\"Acme Co\"")
                .contains("\"email\":\"owner@acme.example\"")
                .contains("\"fail_existing\":\"0\"");
    }

    @Test
    void createInvoiceSendsALineItemForTheFullAmountAndReturnsTheShortUrl() throws Exception {
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            receivedBodies.add(readBody(exchange.getRequestBody()));
            byte[] payload = ("{\"id\":\"inv_live1\",\"status\":\"issued\",\"short_url\":\"https://rzp.io/i/abc123\"}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_key");
        properties.setKeySecret("rzp_test_secret");
        RazorpayClient client = new RazorpayClient(objectMapper, properties, baseUrl);

        RazorpayInvoiceResult result = client.createInvoice(
                "cust_live1", "August 2026 subscription", 499900L, "INR", "STT: 120 min; LLM: 4200 tokens");

        assertThat(result.razorpayInvoiceId()).isEqualTo("inv_live1");
        assertThat(result.shortUrl()).isEqualTo("https://rzp.io/i/abc123");
        assertThat(receivedPaths).containsExactly("/v1/invoices");
        assertThat(receivedBodies.get(0))
                .contains("\"type\":\"invoice\"")
                .contains("\"customer_id\":\"cust_live1\"")
                .contains("\"amount\":499900")
                .contains("\"currency\":\"INR\"")
                // Razorpay's own API rejects a plain string here (confirmed against the live API:
                // 400 BAD_REQUEST_ERROR "Notes should be provided as a dictionary") -- must be an
                // object.
                .contains("\"notes\":{\"usage\":\"STT: 120 min; LLM: 4200 tokens\"}");
    }

    @Test
    void createOrderSendsAutoCaptureAndReturnsTheOrderId() throws Exception {
        server.createContext("/", exchange -> {
            receivedPaths.add(exchange.getRequestURI().getPath());
            receivedBodies.add(readBody(exchange.getRequestBody()));
            byte[] payload = ("{\"id\":\"order_live1\",\"entity\":\"order\",\"amount\":50000,"
                    + "\"currency\":\"INR\",\"status\":\"created\"}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_key");
        properties.setKeySecret("rzp_test_secret");
        RazorpayClient client = new RazorpayClient(objectMapper, properties, baseUrl);

        RazorpayOrderResult result = client.createOrder(50000L, "INR", "receipt_1");

        assertThat(result.orderId()).isEqualTo("order_live1");
        assertThat(result.amountPaise()).isEqualTo(50000L);
        assertThat(result.currency()).isEqualTo("INR");
        assertThat(receivedPaths).containsExactly("/v1/orders");
        assertThat(receivedBodies.get(0))
                .contains("\"amount\":50000")
                .contains("\"currency\":\"INR\"")
                .contains("\"payment_capture\":1")
                .contains("\"receipt\":\"receipt_1\"");
    }

    @Test
    void createOrderOmitsReceiptWhenNotSupplied() throws Exception {
        server.createContext("/", exchange -> {
            receivedBodies.add(readBody(exchange.getRequestBody()));
            byte[] payload = "{\"id\":\"order_live2\",\"amount\":100,\"currency\":\"INR\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_key");
        properties.setKeySecret("rzp_test_secret");
        RazorpayClient client = new RazorpayClient(objectMapper, properties, baseUrl);

        client.createOrder(100L, "INR", null);

        assertThat(receivedBodies.get(0)).doesNotContain("receipt");
    }

    @Test
    void aNonSuccessResponseThrowsWithTheRealRazorpayErrorMessage() throws Exception {
        server.createContext("/", exchange -> {
            byte[] payload = "{\"error\":{\"code\":\"BAD_REQUEST_ERROR\",\"description\":\"customer_id is invalid\"}}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
        resolveBaseUrl();
        RazorpayProperties properties = new RazorpayProperties();
        properties.setKeyId("rzp_test_key");
        properties.setKeySecret("rzp_test_secret");
        RazorpayClient client = new RazorpayClient(objectMapper, properties, baseUrl);

        assertThatThrownBy(() -> client.createInvoice("cust_bad", "desc", 100L, "INR", null))
                .isInstanceOf(RazorpayApiException.class)
                .hasMessageContaining("customer_id is invalid");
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
