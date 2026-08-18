package com.holos.webhook;

import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/**
 * Two steps, the same poll: fan out newly-outboxed events into per-subscription
 * {@link WebhookDelivery} rows, then attempt delivery of whatever is still
 * {@link WebhookDeliveryStatus#PENDING} — including rows from a previous poll's retries. One
 * {@code @Transactional} method wrapping HTTP calls, the same transaction shape
 * {@code CampaignDispatcher.dispatchPendingCalls} already established in this codebase for the
 * identical "claim then call an external service" pattern, kept consistent rather than introducing
 * a different boundary here.
 *
 * <p>Disabled by default like every other real provider/relay integration in this codebase — a
 * webhook delivery is a real outbound HTTP call to a tenant-supplied URL, not something that should
 * start firing the moment a deployment boots.
 *
 * <p><b>A real, pre-existing gap surfaced only by live-verifying this relay against a running app,
 * not by inspection.</b> Fan-out silently skips any event whose {@code tenantId} is {@code null} —
 * not a defensive guard against something hypothetical, but a real, frequent case:
 * {@code DomainEvent.now()} reads {@code TenantContextHolder}, which only {@code TenantContextInterceptor}
 * populates, and only for routes carrying a {@code {tenantId}} path variable. Every event published
 * from {@code /api/v1/ai/sessions} (no such path variable) or a Twilio/Exotel webhook (also none)
 * carries a null {@code tenantId} today, so no webhook subscription can ever match it — those
 * events simply cannot fan out to anyone, not because of a bug in this relay, but because nothing
 * upstream told it which tenant they belonged to. Fixing that is a real, separate architectural
 * change (either every such route needs its own {@code TenantContextHolder.set}, or the affected
 * services need to switch to {@code DomainEvent.forTenant}), out of this slice's scope; one
 * narrowly-justified instance of it ({@code TenantOnboardingService}, which already has the tenant
 * id in hand) was fixed alongside this relay since nothing else could be live-verified without it.
 */
@Component
@ConditionalOnProperty(prefix = "agent.webhook-relay", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(WebhookRelayProperties.class)
public class WebhookDeliveryRelay {

    private static final Logger log = LoggerFactory.getLogger(WebhookDeliveryRelay.class);

    private final OutboxEventRepository outboxEventRepository;
    private final WebhookSubscriptionRepository subscriptionRepository;
    private final WebhookDeliveryRepository deliveryRepository;
    private final WebhookDeliveryClient deliveryClient;
    private final WebhookRelayProperties properties;

    public WebhookDeliveryRelay(
            OutboxEventRepository outboxEventRepository,
            WebhookSubscriptionRepository subscriptionRepository,
            WebhookDeliveryRepository deliveryRepository,
            WebhookDeliveryClient deliveryClient,
            WebhookRelayProperties properties
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.deliveryRepository = deliveryRepository;
        this.deliveryClient = deliveryClient;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${agent.webhook-relay.fixed-delay}")
    @Transactional
    public void relay() {
        fanOutPendingEvents();
        deliverPendingWebhooks();
    }

    private void fanOutPendingEvents() {
        List<OutboxEvent> batch = outboxEventRepository.lockBatchUnfannedOutForWebhooks(
                PageRequest.of(0, properties.getBatchSize()));
        if (batch.isEmpty()) {
            return;
        }
        Instant fannedOutAt = Instant.now();
        for (OutboxEvent event : batch) {
            if (event.getTenantId() != null) {
                for (WebhookSubscription subscription
                        : subscriptionRepository.findByTenantIdAndEnabledTrue(event.getTenantId())) {
                    if (subscription.matches(event.getType())) {
                        deliveryRepository.save(new WebhookDelivery(subscription.getId(), event.getId()));
                    }
                }
            }
            event.markWebhookFannedOut(fannedOutAt);
        }
        outboxEventRepository.saveAll(batch);
    }

    private void deliverPendingWebhooks() {
        List<WebhookDelivery> batch = deliveryRepository.lockPendingBatch(PageRequest.of(0, properties.getBatchSize()));
        for (WebhookDelivery delivery : batch) {
            Optional<WebhookSubscription> subscription = subscriptionRepository.findById(delivery.getSubscriptionId());
            Optional<OutboxEvent> event = outboxEventRepository.findById(delivery.getOutboxEventId());
            if (subscription.isEmpty() || event.isEmpty() || !subscription.get().isEnabled()) {
                // The subscription was deleted or disabled after fan-out queued this delivery, or
                // the event row is somehow gone -- nothing left to retry toward, so this delivery
                // is abandoned rather than retried forever against a target that will never exist.
                delivery.markAttemptFailed("Subscription or event no longer available", properties.getMaxAttempts());
                deliveryRepository.save(delivery);
                continue;
            }
            attemptDelivery(delivery, subscription.get(), event.get());
        }
    }

    private void attemptDelivery(WebhookDelivery delivery, WebhookSubscription subscription, OutboxEvent event) {
        try {
            String body = deliveryClient.buildBody(event);
            deliveryClient.deliver(subscription.getTargetUrl(), body, subscription.getSecret());
            delivery.markDelivered();
            log.info("Webhook delivered subscriptionId={} eventType={}", subscription.getId(), event.getType());
        } catch (WebhookDeliveryException exception) {
            delivery.markAttemptFailed(exception.getMessage(), properties.getMaxAttempts());
            log.warn("Webhook delivery failed subscriptionId={} eventType={} attempts={}: {}",
                    subscription.getId(), event.getType(), delivery.getAttempts(), exception.getMessage());
        }
        deliveryRepository.save(delivery);
    }
}
