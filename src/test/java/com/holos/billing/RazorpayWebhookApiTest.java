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

    @Test
    void invoicePaidWithAValidSignatureMarksTheMatchingInvoicePaid() throws Exception {
        BillingInvoice invoice = invoiceRepository.save(new BillingInvoice(
                "razorpay-webhook-tenant", Instant.parse("2026-08-01T00:00:00Z"), Instant.parse("2026-08-31T23:59:59Z"),
                50000L, "INR", "inv_webhook_1", "https://rzp.io/i/webhook1", BillingInvoiceStatus.ISSUED));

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
                50000L, "INR", "inv_webhook_2", "https://rzp.io/i/webhook2", BillingInvoiceStatus.ISSUED));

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
                50000L, "INR", "inv_webhook_3", "https://rzp.io/i/webhook3", BillingInvoiceStatus.ISSUED));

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
