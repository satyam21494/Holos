package com.holos.billing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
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
 * HttpServer}, the same discipline {@link CheckoutOrderCreationApiTest} already established for
 * the sibling generic-checkout endpoint -- proves the full controller-to-real-HTTP-client path for
 * a plan-upgrade order, including that the amount actually sent to Razorpay is the rate-card price
 * plus GST ({@link BillingPlanPolicy#monthlyAmountPaise}, {@link BillingTaxPolicy}), not something
 * the client controls. */
@SpringBootTest(properties = {
        "agent.provider.billing=razorpay",
        "agent.razorpay.key-id=rzp_test_planupgrade_key",
        "agent.razorpay.key-secret=rzp_test_planupgrade_secret"
})
@AutoConfigureMockMvc
class PlanUpgradeOrderCreationApiTest {

    private static HttpServer server;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void razorpayBaseUrl(DynamicPropertyRegistry registry) throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        registry.add("agent.razorpay.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void resetHandlers() {
        server.removeContext("/v1/orders");
        server.removeContext("/v1/customers");
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @Test
    void createOrderChargesExactlyTheStarterRateCardPriceAgainstARealRazorpayResponse() throws Exception {
        String tenant = "plan-upgrade-real-gateway";
        server.createContext("/v1/customers", exchange -> respond(exchange, 200, "{\"id\":\"cust_real1\"}"));
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                tenant, "Real Gateway Co", IndustryType.RETAIL, null, null,
                                "owner@realgateway.example", null, null))))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/billing/account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SelectBillingPlanRequest(BillingPlan.FREE))))
                .andExpect(status().isOk());

        long starterPrice = BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER);
        long taxPaise = BillingTaxPolicy.taxPaise(starterPrice);
        long totalPaise = starterPrice + taxPaise;
        server.createContext("/v1/orders", exchange -> {
            String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (!requestBody.contains("\"amount\":" + totalPaise)) {
                respond(exchange, 400, "{\"error\":{\"description\":\"unexpected amount: " + requestBody + "\"}}");
                return;
            }
            respond(exchange, 200,
                    "{\"id\":\"order_real_upgrade\",\"amount\":" + totalPaise + ",\"currency\":\"INR\",\"status\":\"created\"}");
        });

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlanUpgradeOrderRequest(BillingPlan.STARTER, null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value("order_real_upgrade"))
                .andExpect(jsonPath("$.amountPaise").value(starterPrice))
                .andExpect(jsonPath("$.taxPaise").value(taxPaise))
                .andExpect(jsonPath("$.totalAmountPaise").value(totalPaise))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.plan").value("STARTER"))
                .andExpect(jsonPath("$.keyId").value("rzp_test_planupgrade_key"));
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, payload.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(payload);
        }
    }
}
