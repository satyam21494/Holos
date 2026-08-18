package com.holos.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WebhookDeliveryTest {

    @Test
    void newDeliveryStartsPending() {
        WebhookDelivery delivery = new WebhookDelivery(1L, 2L);

        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.PENDING);
        assertThat(delivery.getAttempts()).isZero();
    }

    @Test
    void markDeliveredIsTerminal() {
        WebhookDelivery delivery = new WebhookDelivery(1L, 2L);

        delivery.markDelivered();

        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.DELIVERED);
        assertThat(delivery.getAttempts()).isEqualTo(1);
        assertThat(delivery.getDeliveredAt()).isNotNull();
    }

    @Test
    void aFailedAttemptBelowMaxAttemptsStaysPendingForRetry() {
        WebhookDelivery delivery = new WebhookDelivery(1L, 2L);

        delivery.markAttemptFailed("connection refused", 3);

        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.PENDING);
        assertThat(delivery.getAttempts()).isEqualTo(1);
        assertThat(delivery.getLastError()).isEqualTo("connection refused");
    }

    @Test
    void reachingMaxAttemptsMarksItTerminallyFailed() {
        WebhookDelivery delivery = new WebhookDelivery(1L, 2L);

        delivery.markAttemptFailed("timeout", 2);
        delivery.markAttemptFailed("timeout", 2);

        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.FAILED);
        assertThat(delivery.getAttempts()).isEqualTo(2);
    }
}
