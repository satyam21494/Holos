package com.holos.billing;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Covers {@link BillingPlanUpgradeService} under the default {@code mock} Razorpay gateway (not
 * overridden here) -- everything that doesn't need a real outbound HTTP call: the FREE/ENTERPRISE
 * no-self-serve-price rejection, the mock-gateway 503 for a real order, signature verification
 * (a pure local HMAC check either way), the actual plan-change/payment-recording side effects of a
 * verified payment, duplicate-payment rejection, and {@link BillingInvoiceService#
 * generateSubscriptionInvoice}'s rate-card-derived amount. The real-gateway order-creation happy
 * path is covered separately in {@link CheckoutOrderCreationApiTest}'s style for the sibling
 * checkout endpoint -- the HTTP client code paths are identical, only the caller differs.
 */
@SpringBootTest(properties = {
        "agent.razorpay.key-id=rzp_test_upgrade_key",
        "agent.razorpay.key-secret=rzp_test_upgrade_secret"
})
@AutoConfigureMockMvc
class BillingPlanUpgradeApiTest {

    private static final String KEY_SECRET = "rzp_test_upgrade_secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BillingCheckoutOrderRepository checkoutOrderRepository;

    /** Stands in for {@link BillingPlanUpgradeService#createOrder} actually having run against a
     * real gateway -- this test class runs under the default mock gateway (which can't produce a
     * real order at all, see {@code creatingAnOrderUnderTheDefaultMockProviderReturns503...}
     * below), so {@code /plan-upgrade/orders/verify}'s own order lookup needs a real {@link
     * BillingCheckoutOrder} row to find, the same one a real create-order call would have left. */
    private void seedCheckoutOrder(String tenantId, BillingPlan plan, String orderId, long amountPaise) {
        checkoutOrderRepository.save(new BillingCheckoutOrder(
                tenantId, plan, null, orderId, true, amountPaise, BillingTaxPolicy.taxPaise(amountPaise), 0, "INR"));
    }

    private void onboard(String tenantId) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                tenantId, "Plan Upgrade Test Co", IndustryType.RETAIL, null, null,
                                "owner@planupgradetest.example", null, null))))
                .andExpect(status().isCreated());
    }

    private void selectPlan(String tenantId, BillingPlan plan) throws Exception {
        mockMvc.perform(put("/api/v1/tenants/" + tenantId + "/billing/account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SelectBillingPlanRequest(plan))))
                .andExpect(status().isOk());
    }

    private String sign(String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(KEY_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }

    @Test
    void creatingAnOrderWithoutABillingAccountIs404() throws Exception {
        String tenant = "plan-upgrade-no-account";
        onboard(tenant);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlanUpgradeOrderRequest(BillingPlan.STARTER, null))))
                .andExpect(status().isNotFound());
    }

    @Test
    void creatingAnOrderForFreeIsRejectedAsNotSelfServe() throws Exception {
        String tenant = "plan-upgrade-free";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.STARTER);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlanUpgradeOrderRequest(BillingPlan.FREE, null))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creatingAnOrderForEnterpriseIsRejectedAsNotSelfServe() throws Exception {
        String tenant = "plan-upgrade-enterprise";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.STARTER);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlanUpgradeOrderRequest(BillingPlan.ENTERPRISE, null))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creatingAnOrderUnderTheDefaultMockProviderReturns503NotABrokenOrder() throws Exception {
        String tenant = "plan-upgrade-mock-provider";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.FREE);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlanUpgradeOrderRequest(BillingPlan.GROWTH, null))))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void verifyingAValidSignatureActuallyChangesThePlanAndRecordsTheSucceededPayment() throws Exception {
        String tenant = "plan-upgrade-verified";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.FREE);

        String orderId = "order_upgrade_1";
        String paymentId = "pay_upgrade_1";
        seedCheckoutOrder(tenant, BillingPlan.STARTER, orderId, BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER));
        String signature = sign(orderId + "|" + paymentId);
        VerifyPlanUpgradeRequest request = new VerifyPlanUpgradeRequest(BillingPlan.STARTER, orderId, paymentId, signature);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.account.plan").value("STARTER"))
                .andExpect(jsonPath("$.payment.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.payment.providerPaymentId").value(paymentId));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/account"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("STARTER"));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].provider").value("RAZORPAY"))
                .andExpect(jsonPath("$[0].status").value("SUCCEEDED"));
    }

    @Test
    void verifyingATamperedSignatureLeavesThePlanUnchangedAndRecordsAFailedPayment() throws Exception {
        String tenant = "plan-upgrade-tampered";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.FREE);

        String orderId = "order_upgrade_2";
        String paymentId = "pay_upgrade_2";
        seedCheckoutOrder(tenant, BillingPlan.STARTER, orderId, BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER));
        String signature = sign(orderId + "|" + "a_different_payment");
        VerifyPlanUpgradeRequest request = new VerifyPlanUpgradeRequest(BillingPlan.STARTER, orderId, paymentId, signature);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.verified").value(false))
                .andExpect(jsonPath("$.account").doesNotExist())
                .andExpect(jsonPath("$.payment.status").value("FAILED"))
                .andExpect(jsonPath("$.payment.failureCode").value("SIGNATURE_MISMATCH"));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/account"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("FREE"));
    }

    @Test
    void verifyingTheSamePaymentIdTwiceIsRejectedAsAlreadyProcessed() throws Exception {
        String tenant = "plan-upgrade-duplicate";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.FREE);

        String orderId = "order_upgrade_3";
        String paymentId = "pay_upgrade_3";
        seedCheckoutOrder(tenant, BillingPlan.STARTER, orderId, BillingPlanPolicy.monthlyAmountPaise(BillingPlan.STARTER));
        String signature = sign(orderId + "|" + paymentId);
        VerifyPlanUpgradeRequest request = new VerifyPlanUpgradeRequest(BillingPlan.STARTER, orderId, paymentId, signature);
        String body = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders/verify")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/plan-upgrade/orders/verify")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void aSubscriptionInvoiceUsesTheTenantsActualPlanPriceNotAnArbitraryAmount() throws Exception {
        String tenant = "plan-upgrade-subscription-invoice";
        onboard(tenant);
        selectPlan(tenant, BillingPlan.GROWTH);

        GenerateSubscriptionInvoiceRequest request = new GenerateSubscriptionInvoiceRequest(
                Instant.parse("2026-09-01T00:00:00Z"), Instant.parse("2026-09-30T23:59:59Z"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/invoices/subscription")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountPaise").value(BillingPlanPolicy.monthlyAmountPaise(BillingPlan.GROWTH)))
                .andExpect(jsonPath("$.currency").value("INR"));
    }

    @Test
    void aSubscriptionInvoiceWithoutABillingAccountIs404() throws Exception {
        String tenant = "plan-upgrade-subscription-no-account";
        onboard(tenant);

        GenerateSubscriptionInvoiceRequest request = new GenerateSubscriptionInvoiceRequest(
                Instant.parse("2026-09-01T00:00:00Z"), Instant.parse("2026-09-30T23:59:59Z"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/billing/invoices/subscription")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }
}
