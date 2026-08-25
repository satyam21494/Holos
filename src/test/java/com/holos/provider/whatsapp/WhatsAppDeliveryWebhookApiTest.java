package com.holos.provider.whatsapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** The H1 fix, WhatsApp side — see {@code SmsAndRecordingCallbackApiTest} for the SMS equivalent. */
@SpringBootTest(properties = {
        "agent.whatsapp.webhook.validate-webhook=true",
        "agent.whatsapp.webhook.webhook-secret=whatsapp-shared-secret"
})
@AutoConfigureMockMvc
class WhatsAppDeliveryWebhookApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WhatsAppDeliveryRepository deliveries;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void aDeliveryWebhookWithoutTheSecretIsRejectedBeforeAnyDeliveryIsTouched() throws Exception {
        WhatsAppDelivery delivery = deliveries.save(new WhatsAppDelivery(
                "whatsapp-webhook-tenant", null, "+15551234567", WhatsAppMessageType.TEXT, "hash"));

        mockMvc.perform(post("/api/v1/tenants/whatsapp-webhook-tenant/whatsapp/webhooks/delivery")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new WhatsAppController.WhatsAppReceiptRequest(
                                delivery.getDeliveryId(), null, "DELIVERED", null, null))))
                .andExpect(status().isForbidden());

        WhatsAppDelivery unchanged = deliveries.findByDeliveryIdAndTenantId(delivery.getDeliveryId(), "whatsapp-webhook-tenant").orElseThrow();
        assertThat(unchanged.getStatus()).isEqualTo(WhatsAppDeliveryStatus.QUEUED);
    }

    @Test
    void aDeliveryWebhookWithTheCorrectSecretIsAccepted() throws Exception {
        WhatsAppDelivery delivery = deliveries.save(new WhatsAppDelivery(
                "whatsapp-webhook-tenant-2", null, "+15551234567", WhatsAppMessageType.TEXT, "hash"));

        mockMvc.perform(post("/api/v1/tenants/whatsapp-webhook-tenant-2/whatsapp/webhooks/delivery")
                        .header("X-Webhook-Secret", "whatsapp-shared-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new WhatsAppController.WhatsAppReceiptRequest(
                                delivery.getDeliveryId(), null, "DELIVERED", null, null))))
                .andExpect(status().isNoContent());

        WhatsAppDelivery updated = deliveries.findByDeliveryIdAndTenantId(delivery.getDeliveryId(), "whatsapp-webhook-tenant-2").orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(WhatsAppDeliveryStatus.DELIVERED);
    }
}
