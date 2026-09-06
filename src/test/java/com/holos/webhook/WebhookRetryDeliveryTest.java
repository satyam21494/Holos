package com.holos.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** {@link WebhookSubscriptionService#retryDelivery} -- a real, immediate retry, not just a
 * flip-back-to-PENDING for the (disabled-by-default) relay's next poll. Mirrors
 * {@link WebhookDeliveryRelayTest}'s own mocked-client, reflection-set-id pattern rather than a
 * full MockMvc round trip, since the interesting behavior here is entirely in the service. */
class WebhookRetryDeliveryTest {

    private final WebhookSubscriptionRepository subscriptionRepository = mock(WebhookSubscriptionRepository.class);
    private final WebhookDeliveryRepository deliveryRepository = mock(WebhookDeliveryRepository.class);
    private final OutboxEventRepository outboxEventRepository = mock(OutboxEventRepository.class);
    private final WebhookDeliveryClient deliveryClient = mock(WebhookDeliveryClient.class);
    private final WebhookSubscriptionService service = new WebhookSubscriptionService(
            subscriptionRepository, deliveryRepository, outboxEventRepository, deliveryClient, new WebhookRelayProperties());

    @Test
    void aSuccessfulRetryMarksTheDeliveryDelivered() {
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", "CallCompleted", "secret");
        setSubscriptionId(subscription, 10L);
        OutboxEvent event = new OutboxEvent("CallCompleted", "call-1", "acme-bank", Instant.now(), "{}");
        setEventId(event, 1L);
        WebhookDelivery delivery = new WebhookDelivery(10L, 1L);
        delivery.markAttemptFailed("timed out", 5);

        when(deliveryRepository.findById(99L)).thenReturn(Optional.of(delivery));
        when(subscriptionRepository.findByIdAndTenantId(10L, "acme-bank")).thenReturn(Optional.of(subscription));
        when(outboxEventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(deliveryClient.buildBody(event)).thenReturn("{}");
        when(deliveryRepository.save(delivery)).thenReturn(delivery);

        WebhookDelivery result = service.retryDelivery("acme-bank", 99L);

        assertThat(result.getStatus()).isEqualTo(WebhookDeliveryStatus.DELIVERED);
    }

    @Test
    void aFailingRetryStillCountsTowardMaxAttempts() {
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", "CallCompleted", "secret");
        setSubscriptionId(subscription, 10L);
        OutboxEvent event = new OutboxEvent("CallCompleted", "call-1", "acme-bank", Instant.now(), "{}");
        setEventId(event, 1L);
        WebhookDelivery delivery = new WebhookDelivery(10L, 1L);
        delivery.markAttemptFailed("first failure", 5);
        delivery.markAttemptFailed("second failure", 5);

        when(deliveryRepository.findById(99L)).thenReturn(Optional.of(delivery));
        when(subscriptionRepository.findByIdAndTenantId(10L, "acme-bank")).thenReturn(Optional.of(subscription));
        when(outboxEventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(deliveryClient.buildBody(event)).thenReturn("{}");
        doThrow(new WebhookDeliveryException("still down")).when(deliveryClient).deliver(anyString(), anyString(), anyString());
        when(deliveryRepository.save(delivery)).thenReturn(delivery);

        WebhookDelivery result = service.retryDelivery("acme-bank", 99L);

        assertThat(result.getAttempts()).isEqualTo(3);
        assertThat(result.getStatus()).isEqualTo(WebhookDeliveryStatus.PENDING);
    }

    @Test
    void retryingAnotherTenantsDeliveryIsRejected() {
        WebhookSubscription subscription = new WebhookSubscription("other-tenant", "https://example.com/hook", "CallCompleted", "secret");
        setSubscriptionId(subscription, 10L);
        WebhookDelivery delivery = new WebhookDelivery(10L, 1L);

        when(deliveryRepository.findById(99L)).thenReturn(Optional.of(delivery));
        when(subscriptionRepository.findByIdAndTenantId(10L, "acme-bank")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.retryDelivery("acme-bank", 99L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void retryingAnUnknownDeliveryIsRejected() {
        when(deliveryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.retryDelivery("acme-bank", 99L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private void setSubscriptionId(WebhookSubscription subscription, Long id) {
        try {
            var field = WebhookSubscription.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(subscription, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private void setEventId(OutboxEvent event, Long id) {
        try {
            var field = OutboxEvent.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(event, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
