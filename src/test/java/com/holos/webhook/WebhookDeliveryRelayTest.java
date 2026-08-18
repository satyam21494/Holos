package com.holos.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;

class WebhookDeliveryRelayTest {

    @Test
    void fanOutQueuesADeliveryForEachEnabledSubscriptionMatchingTheEventType() {
        OutboxEventRepository outboxEventRepository = mock(OutboxEventRepository.class);
        WebhookSubscriptionRepository subscriptionRepository = mock(WebhookSubscriptionRepository.class);
        WebhookDeliveryRepository deliveryRepository = mock(WebhookDeliveryRepository.class);
        WebhookDeliveryClient deliveryClient = mock(WebhookDeliveryClient.class);

        OutboxEvent event = new OutboxEvent("CallCompleted", "call-1", "acme-bank", Instant.now(), "{}");
        setId(event, 1L);
        when(outboxEventRepository.lockBatchUnfannedOutForWebhooks(any(Pageable.class))).thenReturn(List.of(event));

        WebhookSubscription matching = new WebhookSubscription("acme-bank", "https://example.com/hook", "CallCompleted", "secret");
        setSubscriptionId(matching, 10L);
        WebhookSubscription nonMatching = new WebhookSubscription("acme-bank", "https://example.com/other", "CardBlocked", "secret");
        setSubscriptionId(nonMatching, 11L);
        when(subscriptionRepository.findByTenantIdAndEnabledTrue("acme-bank"))
                .thenReturn(List.of(matching, nonMatching));
        when(deliveryRepository.lockPendingBatch(any(Pageable.class))).thenReturn(List.of());

        WebhookDeliveryRelay relay = new WebhookDeliveryRelay(
                outboxEventRepository, subscriptionRepository, deliveryRepository, deliveryClient, properties());

        relay.relay();

        ArgumentCaptor<WebhookDelivery> captor = ArgumentCaptor.forClass(WebhookDelivery.class);
        verify(deliveryRepository).save(captor.capture());
        assertThat(captor.getValue().getSubscriptionId()).isEqualTo(10L);
        assertThat(captor.getValue().getOutboxEventId()).isEqualTo(1L);
        assertThat(event.getWebhookFannedOutAt()).isNotNull();
    }

    @Test
    void deliveryPostsTheEventAndMarksItDelivered() {
        OutboxEventRepository outboxEventRepository = mock(OutboxEventRepository.class);
        WebhookSubscriptionRepository subscriptionRepository = mock(WebhookSubscriptionRepository.class);
        WebhookDeliveryRepository deliveryRepository = mock(WebhookDeliveryRepository.class);
        WebhookDeliveryClient deliveryClient = mock(WebhookDeliveryClient.class);
        when(outboxEventRepository.lockBatchUnfannedOutForWebhooks(any(Pageable.class))).thenReturn(List.of());

        OutboxEvent event = new OutboxEvent("CallCompleted", "call-1", "acme-bank", Instant.now(), "{}");
        setId(event, 1L);
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", null, "secret");
        setSubscriptionId(subscription, 10L);
        WebhookDelivery delivery = new WebhookDelivery(10L, 1L);
        when(deliveryRepository.lockPendingBatch(any(Pageable.class))).thenReturn(List.of(delivery));
        when(subscriptionRepository.findById(10L)).thenReturn(Optional.of(subscription));
        when(outboxEventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(deliveryClient.buildBody(event)).thenReturn("{\"type\":\"CallCompleted\"}");

        WebhookDeliveryRelay relay = new WebhookDeliveryRelay(
                outboxEventRepository, subscriptionRepository, deliveryRepository, deliveryClient, properties());

        relay.relay();

        verify(deliveryClient).deliver("https://example.com/hook", "{\"type\":\"CallCompleted\"}", "secret");
        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.DELIVERED);
        verify(deliveryRepository).save(delivery);
    }

    @Test
    void aFailedDeliveryIsMarkedForRetryRatherThanSilentlyDropped() {
        OutboxEventRepository outboxEventRepository = mock(OutboxEventRepository.class);
        WebhookSubscriptionRepository subscriptionRepository = mock(WebhookSubscriptionRepository.class);
        WebhookDeliveryRepository deliveryRepository = mock(WebhookDeliveryRepository.class);
        WebhookDeliveryClient deliveryClient = mock(WebhookDeliveryClient.class);
        when(outboxEventRepository.lockBatchUnfannedOutForWebhooks(any(Pageable.class))).thenReturn(List.of());

        OutboxEvent event = new OutboxEvent("CallCompleted", "call-1", "acme-bank", Instant.now(), "{}");
        setId(event, 1L);
        WebhookSubscription subscription = new WebhookSubscription("acme-bank", "https://example.com/hook", null, "secret");
        setSubscriptionId(subscription, 10L);
        WebhookDelivery delivery = new WebhookDelivery(10L, 1L);
        when(deliveryRepository.lockPendingBatch(any(Pageable.class))).thenReturn(List.of(delivery));
        when(subscriptionRepository.findById(10L)).thenReturn(Optional.of(subscription));
        when(outboxEventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(deliveryClient.buildBody(event)).thenReturn("{}");
        doThrow(new WebhookDeliveryException("connection refused")).when(deliveryClient)
                .deliver(anyString(), anyString(), anyString());

        WebhookDeliveryRelay relay = new WebhookDeliveryRelay(
                outboxEventRepository, subscriptionRepository, deliveryRepository, deliveryClient, properties());

        relay.relay();

        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.PENDING);
        assertThat(delivery.getAttempts()).isEqualTo(1);
        assertThat(delivery.getLastError()).isEqualTo("connection refused");
    }

    @Test
    void aDeliveryWhoseSubscriptionWasDeletedIsAbandonedNotRetriedForever() {
        OutboxEventRepository outboxEventRepository = mock(OutboxEventRepository.class);
        WebhookSubscriptionRepository subscriptionRepository = mock(WebhookSubscriptionRepository.class);
        WebhookDeliveryRepository deliveryRepository = mock(WebhookDeliveryRepository.class);
        WebhookDeliveryClient deliveryClient = mock(WebhookDeliveryClient.class);
        when(outboxEventRepository.lockBatchUnfannedOutForWebhooks(any(Pageable.class))).thenReturn(List.of());

        WebhookDelivery delivery = new WebhookDelivery(10L, 1L);
        when(deliveryRepository.lockPendingBatch(any(Pageable.class))).thenReturn(List.of(delivery));
        when(subscriptionRepository.findById(10L)).thenReturn(Optional.empty());

        WebhookRelayProperties properties = new WebhookRelayProperties();
        properties.setMaxAttempts(1);
        WebhookDeliveryRelay relay = new WebhookDeliveryRelay(
                outboxEventRepository, subscriptionRepository, deliveryRepository, deliveryClient, properties);

        relay.relay();

        assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.FAILED);
        verify(deliveryClient, never()).deliver(anyString(), anyString(), anyString());
    }

    private WebhookRelayProperties properties() {
        return new WebhookRelayProperties();
    }

    private void setId(OutboxEvent event, Long id) {
        try {
            var field = OutboxEvent.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(event, id);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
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
}
