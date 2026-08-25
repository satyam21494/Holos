package com.holos.controller;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.provider.sms.SmsDelivery;
import com.holos.provider.sms.SmsDeliveryRepository;
import com.holos.provider.sms.SmsDeliveryStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The H1 fix: the delivery webhook used to accept any caller's status claim with no tenant scoping
 * when {@code tenantId} was omitted, and no signature/secret check at all. This proves both are now
 * closed — see {@code WhatsAppApiTest} for the WhatsApp-side equivalent.
 */
@SpringBootTest(properties = {
        "agent.sms.webhook.validate-webhook=true",
        "agent.sms.webhook.webhook-secret=sms-shared-secret"
})
@AutoConfigureMockMvc
class SmsAndRecordingCallbackApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SmsDeliveryRepository deliveries;

    @Test
    void aDeliveryWebhookWithoutTheSecretIsRejectedBeforeAnyDeliveryIsTouched() throws Exception {
        SmsDelivery delivery = deliveries.save(new SmsDelivery("sms-webhook-tenant", "+15551234567", "hash", "TWILIO", "TEXT", null));

        mockMvc.perform(post("/webhooks/sms/delivery")
                        .param("provider", "TWILIO")
                        .param("tenantId", "sms-webhook-tenant")
                        .param("deliveryId", delivery.getDeliveryId())
                        .param("status", "DELIVERED"))
                .andExpect(status().isForbidden());

        assertStatusUnchanged(delivery.getDeliveryId());
    }

    @Test
    void aDeliveryWebhookWithTheCorrectSecretAndTenantIsAccepted() throws Exception {
        SmsDelivery delivery = deliveries.save(new SmsDelivery("sms-webhook-tenant-2", "+15551234567", "hash", "TWILIO", "TEXT", null));

        mockMvc.perform(post("/webhooks/sms/delivery")
                        .header("X-Webhook-Secret", "sms-shared-secret")
                        .param("provider", "TWILIO")
                        .param("tenantId", "sms-webhook-tenant-2")
                        .param("deliveryId", delivery.getDeliveryId())
                        .param("status", "DELIVERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("accepted")));

        SmsDelivery updated = deliveries.findById(delivery.getDeliveryId()).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(updated.getStatus()).isEqualTo(SmsDeliveryStatus.DELIVERED);
    }

    @Test
    void aDeliveryWebhookWithNoTenantIdIsRejectedRatherThanFallingBackToAnUnscopedLookup() throws Exception {
        mockMvc.perform(post("/webhooks/sms/delivery")
                        .header("X-Webhook-Secret", "sms-shared-secret")
                        .param("provider", "TWILIO")
                        .param("tenantId", "")
                        .param("status", "DELIVERED"))
                .andExpect(status().isBadRequest());
    }

    private void assertStatusUnchanged(String deliveryId) {
        SmsDelivery unchanged = deliveries.findById(deliveryId).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(unchanged.getStatus()).isEqualTo(SmsDeliveryStatus.QUEUED);
    }
}
