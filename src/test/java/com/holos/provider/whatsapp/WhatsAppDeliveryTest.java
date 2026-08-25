package com.holos.provider.whatsapp;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The M5 regression test: a replayed/out-of-order delivery webhook must not regress a terminal
 * DELIVERED status back to an earlier one. {@code SmsDelivery} already had this guard; this proves
 * {@code WhatsAppDelivery} now matches it. */
class WhatsAppDeliveryTest {

    @Test
    void aDeliveredStatusIsNotRegressedByALaterOutOfOrderWebhook() {
        WhatsAppDelivery delivery = new WhatsAppDelivery("acme-tenant", null, "+15551234567", WhatsAppMessageType.TEXT, "hash");

        delivery.receipt(WhatsAppDeliveryStatus.DELIVERED, null, null);
        assertThat(delivery.getStatus()).isEqualTo(WhatsAppDeliveryStatus.DELIVERED);
        assertThat(delivery.getDeliveredAt()).isNotNull();

        // A late "sent"/"accepted" callback arriving after the "delivered" one must not undo it.
        delivery.receipt(WhatsAppDeliveryStatus.ACCEPTED, null, null);
        assertThat(delivery.getStatus()).isEqualTo(WhatsAppDeliveryStatus.DELIVERED);
    }

    @Test
    void aNonDeliveredStatusStillUpdatesNormallyBeforeDelivery() {
        WhatsAppDelivery delivery = new WhatsAppDelivery("acme-tenant", null, "+15551234567", WhatsAppMessageType.TEXT, "hash");

        delivery.receipt(WhatsAppDeliveryStatus.FAILED, "PROVIDER_ERROR", "rejected");

        assertThat(delivery.getStatus()).isEqualTo(WhatsAppDeliveryStatus.FAILED);
        assertThat(delivery.getErrorCode()).isEqualTo("PROVIDER_ERROR");
    }
}
