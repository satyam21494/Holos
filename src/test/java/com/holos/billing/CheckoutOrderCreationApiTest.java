package com.holos.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** {@code agent.provider.billing=razorpay} (real gateway) pointed at a real local {@code
 * HttpServer}, not a mock -- the full controller-to-HTTP-response path, the same discipline {@code
 * RazorpayWebhookApiTest} already established for the webhook direction. {@link
 * CheckoutControllerApiTest} covers everything that doesn't need a real provider (validation,
 * signature verification, the default-mock-provider 503). */
@SpringBootTest(properties = {
        "agent.provider.billing=razorpay",
        "agent.razorpay.key-id=rzp_test_order_key",
        "agent.razorpay.key-secret=rzp_test_order_secret"
})
@AutoConfigureMockMvc
class CheckoutOrderCreationApiTest {

    private static HttpServer server;

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void razorpayBaseUrl(DynamicPropertyRegistry registry) throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        registry.add("agent.razorpay.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void resetHandlers() {
        server.removeContext("/v1/orders");
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @Test
    void createOrderAgainstARealRazorpayResponseReturnsTheOrderAndThePublicKeyId() throws Exception {
        server.createContext("/v1/orders", exchange -> respond(exchange, 200,
                "{\"id\":\"order_real1\",\"amount\":150000,\"currency\":\"INR\",\"status\":\"created\"}"));

        String body = """
                {"amountPaise":150000,"currency":"INR","receipt":"receipt_checkout_1"}""";

        mockMvc.perform(post("/api/v1/checkout/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("order_real1"))
                .andExpect(jsonPath("$.amountPaise").value(150000))
                .andExpect(jsonPath("$.currency").value("INR"))
                // The public key_id, safe for the frontend -- see CreateCheckoutOrderResponse's javadoc.
                .andExpect(jsonPath("$.keyId").value("rzp_test_order_key"));
    }

    @Test
    void anAuthFailureFromRazorpayMapsTo401() throws Exception {
        server.createContext("/v1/orders", exchange -> respond(exchange, 401,
                "{\"error\":{\"code\":\"BAD_REQUEST_ERROR\",\"description\":\"Authentication failed\"}}"));

        String body = """
                {"amountPaise":10000,"currency":"INR"}""";

        mockMvc.perform(post("/api/v1/checkout/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anyOtherRazorpayErrorMapsTo500() throws Exception {
        server.createContext("/v1/orders", exchange -> respond(exchange, 500, "{\"error\":{\"description\":\"boom\"}}"));

        String body = """
                {"amountPaise":10000,"currency":"INR"}""";

        mockMvc.perform(post("/api/v1/checkout/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isInternalServerError());
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }
}
