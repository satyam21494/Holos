package com.holos.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

/** Signature verification against Razorpay's real documented scheme (see
 * {@code TelephonySignatureValidatorTest} for the unit-level proof) plus the full webhook ->
 * BillingInvoice.markPaid path, seeded through the real repository the same way every other API
 * test in this codebase is. */
@SpringBootTest(properties = "agent.razorpay-webhook.webhook-secret=whsec_test_secret")
@AutoConfigureMockMvc
class RazorpayWebhookApiTest {

    private static final String SECRET = "whsec_test_secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BillingInvoiceRepository invoiceRepository;

    @Autowired
    private BillingPaymentEventRepository paymentEventRepository;

    @Autowired
    private BillingReliabilityRepository reliabilityRepository;

    @Autowired
    private TenantBillingAccountRepository accountRepository;

    @Test
    void invoicePaidWithAValidSignatureMarksTheMatchingInvoicePaid() throws Exception {
        BillingInvoice invoice = invoiceRepository.save(new BillingInvoice(
                "razorpay-webhook-tenant", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, 0L, "INR", "inv_webhook_1", "https://rzp.io/i/webhook1", BillingInvoiceStatus.ISSUED));

        String body = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_webhook_1","payment_id":"pay_webhook_1"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(body))
                        .content(body))
                .andExpect(status().isOk());

        BillingInvoice reloaded = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(BillingInvoiceStatus.PAID);
        assertThat(reloaded.getRazorpayPaymentId()).isEqualTo("pay_webhook_1");
        assertThat(reloaded.getPaidAt()).isNotNull();
    }

    @Test
    void redeliveryOfTheSameEventIsIdempotent() throws Exception {
        invoiceRepository.save(new BillingInvoice(
                "razorpay-webhook-tenant", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, 0L, "INR", "inv_webhook_2", "https://rzp.io/i/webhook2", BillingInvoiceStatus.ISSUED));

        String body = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_webhook_2","payment_id":"pay_webhook_2"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON)
                .header("X-Razorpay-Signature", sign(body)).content(body)).andExpect(status().isOk());
        BillingInvoice firstPaidAt = invoiceRepository.findByRazorpayInvoiceId("inv_webhook_2").orElseThrow();
        Instant paidAt = firstPaidAt.getPaidAt();

        mockMvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON)
                .header("X-Razorpay-Signature", sign(body)).content(body)).andExpect(status().isOk());
        BillingInvoice afterRedelivery = invoiceRepository.findByRazorpayInvoiceId("inv_webhook_2").orElseThrow();

        assertThat(afterRedelivery.getPaidAt()).isEqualTo(paidAt);
    }

    @Test
    void aRequestWithAnInvalidSignatureIsRejectedBeforeTouchingAnyInvoice() throws Exception {
        BillingInvoice invoice = invoiceRepository.save(new BillingInvoice(
                "razorpay-webhook-tenant", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, 0L, "INR", "inv_webhook_3", "https://rzp.io/i/webhook3", BillingInvoiceStatus.ISSUED));

        String body = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_webhook_3","payment_id":"pay_webhook_3"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "0000000000000000000000000000000000000000000000000000000000000000")
                        .content(body))
                .andExpect(status().isForbidden());

        assertThat(invoiceRepository.findById(invoice.getId()).orElseThrow().getStatus())
                .isEqualTo(BillingInvoiceStatus.ISSUED);
    }

    @Test
    void aRequestWithNoSignatureHeaderIsRejected() throws Exception {
        String body = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_webhook_4"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void anEventForAnUnknownInvoiceIsAcknowledgedNotRejected() throws Exception {
        String body = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_never_seen"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(body))
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    void anUnhandledEventTypeIsAcknowledgedAndIgnored() throws Exception {
        String body = """
                {"event":"payment.captured","payload":{"payment":{"entity":{"id":"pay_bare"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(body))
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    void aBarePaymentFailedWithNoInvoiceIdIsAcknowledgedAndIgnored() throws Exception {
        String body = """
                {"event":"payment.failed","payload":{"payment":{"entity":{"id":"pay_bare_failed"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(body))
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    void firstPaymentFailedDegradesReliabilityWithoutBlockingUsage() throws Exception {
        invoiceRepository.save(new BillingInvoice(
                "razorpay-dunning-tenant-1", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, 0L, "INR", "inv_dunning_1", "https://rzp.io/i/dunning1", BillingInvoiceStatus.ISSUED));

        String body = """
                {"event":"payment.failed","payload":{"payment":{"entity":{
                  "id":"pay_dunning_1","invoice_id":"inv_dunning_1",
                  "error_code":"BAD_REQUEST_ERROR","error_description":"card declined"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(body))
                        .content(body))
                .andExpect(status().isOk());

        BillingPaymentEvent event = paymentEventRepository.findFirstByInvoiceIdAndResolvedAtIsNull(
                invoiceRepository.findByRazorpayInvoiceId("inv_dunning_1").orElseThrow().getId()).orElseThrow();
        assertThat(event.getStatus()).isEqualTo(BillingPaymentStatus.FAILED);
        assertThat(event.getFailureCode()).isEqualTo("BAD_REQUEST_ERROR");
        assertThat(event.getAttemptCount()).isEqualTo(1);
        assertThat(reliabilityRepository.findByTenantId("razorpay-dunning-tenant-1").orElseThrow().getState())
                .isEqualTo(BillingReliabilityState.DEGRADED);
    }

    @Test
    void repeatedPaymentFailuresEscalateToReadOnlyThenSuspendTheAccount() throws Exception {
        accountRepository.save(new TenantBillingAccount("razorpay-dunning-tenant-2", BillingPlan.GROWTH, null));
        invoiceRepository.save(new BillingInvoice(
                "razorpay-dunning-tenant-2", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                75000L, 0L, "INR", "inv_dunning_2", "https://rzp.io/i/dunning2", BillingInvoiceStatus.ISSUED));

        for (int attempt = 1; attempt <= 4; attempt++) {
            String body = """
                    {"event":"payment.failed","payload":{"payment":{"entity":{
                      "id":"pay_dunning_2_%d","invoice_id":"inv_dunning_2",
                      "error_code":"GATEWAY_ERROR","error_description":"attempt %d"}}}}""".formatted(attempt, attempt);
            mockMvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON)
                            .header("X-Razorpay-Signature", sign(body)).content(body))
                    .andExpect(status().isOk());

            if (attempt == 2) {
                assertThat(reliabilityRepository.findByTenantId("razorpay-dunning-tenant-2").orElseThrow().getState())
                        .isEqualTo(BillingReliabilityState.READ_ONLY);
            }
        }

        assertThat(reliabilityRepository.findByTenantId("razorpay-dunning-tenant-2").orElseThrow().getState())
                .isEqualTo(BillingReliabilityState.SUSPENDED);
        assertThat(accountRepository.findByTenantId("razorpay-dunning-tenant-2").orElseThrow().getStatus())
                .isEqualTo(BillingAccountStatus.SUSPENDED);
    }

    @Test
    void invoiceExpiredMarksTheInvoiceFailedAndEscalates() throws Exception {
        invoiceRepository.save(new BillingInvoice(
                "razorpay-dunning-tenant-3", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, 0L, "INR", "inv_dunning_3", "https://rzp.io/i/dunning3", BillingInvoiceStatus.ISSUED));

        String body = """
                {"event":"invoice.expired","payload":{"invoice":{"entity":{"id":"inv_dunning_3"}}}}""";

        mockMvc.perform(post("/webhooks/razorpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(body))
                        .content(body))
                .andExpect(status().isOk());

        BillingInvoice invoice = invoiceRepository.findByRazorpayInvoiceId("inv_dunning_3").orElseThrow();
        assertThat(invoice.getStatus()).isEqualTo(BillingInvoiceStatus.FAILED);
        assertThat(reliabilityRepository.findByTenantId("razorpay-dunning-tenant-3").orElseThrow().getState())
                .isEqualTo(BillingReliabilityState.DEGRADED);
    }

    @Test
    void aLaterInvoicePaidResolvesTheOutstandingFailureAndReactivatesASuspendedAccount() throws Exception {
        accountRepository.save(new TenantBillingAccount("razorpay-dunning-tenant-4", BillingPlan.GROWTH, null));
        invoiceRepository.save(new BillingInvoice(
                "razorpay-dunning-tenant-4", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, 0L, "INR", "inv_dunning_4", "https://rzp.io/i/dunning4", BillingInvoiceStatus.ISSUED));

        for (int attempt = 1; attempt <= 4; attempt++) {
            String failBody = """
                    {"event":"payment.failed","payload":{"payment":{"entity":{
                      "id":"pay_dunning_4_%d","invoice_id":"inv_dunning_4","error_code":"GATEWAY_ERROR"}}}}""".formatted(attempt);
            mockMvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON)
                            .header("X-Razorpay-Signature", sign(failBody)).content(failBody))
                    .andExpect(status().isOk());
        }
        assertThat(accountRepository.findByTenantId("razorpay-dunning-tenant-4").orElseThrow().getStatus())
                .isEqualTo(BillingAccountStatus.SUSPENDED);

        String paidBody = """
                {"event":"invoice.paid","payload":{"invoice":{"entity":{"id":"inv_dunning_4","payment_id":"pay_dunning_4_final"}}}}""";
        mockMvc.perform(post("/webhooks/razorpay").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", sign(paidBody)).content(paidBody))
                .andExpect(status().isOk());

        assertThat(reliabilityRepository.findByTenantId("razorpay-dunning-tenant-4").orElseThrow().getState())
                .isEqualTo(BillingReliabilityState.HEALTHY);
        assertThat(accountRepository.findByTenantId("razorpay-dunning-tenant-4").orElseThrow().getStatus())
                .isEqualTo(BillingAccountStatus.ACTIVE);
        BillingPaymentEvent event = paymentEventRepository.findByTenantIdOrderByOccurredAtDesc("razorpay-dunning-tenant-4")
                .get(0);
        assertThat(event.getStatus()).isEqualTo(BillingPaymentStatus.RESOLVED);
        assertThat(event.getResolvedAt()).isNotNull();
    }

    private String sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }
}
