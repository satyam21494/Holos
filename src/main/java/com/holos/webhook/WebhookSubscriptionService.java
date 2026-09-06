package com.holos.webhook;

import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import jakarta.persistence.EntityNotFoundException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** {@code @EnableConfigurationProperties} repeated here (also declared on {@code
 * WebhookDeliveryRelay}) rather than moved -- that relay is {@code @ConditionalOnProperty}-gated
 * and disabled by default, so a manual {@link #retryDelivery} (always reachable, relay running or
 * not) needs its own guaranteed registration of {@link WebhookRelayProperties}; Spring Boot
 * de-duplicates a properties bean already registered elsewhere, so declaring it twice is safe. */
@Service
@EnableConfigurationProperties(WebhookRelayProperties.class)
public class WebhookSubscriptionService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final WebhookSubscriptionRepository repository;
    private final WebhookDeliveryRepository deliveries;
    private final OutboxEventRepository outboxEventRepository;
    private final WebhookDeliveryClient deliveryClient;
    private final WebhookRelayProperties relayProperties;

    public WebhookSubscriptionService(
            WebhookSubscriptionRepository repository,
            WebhookDeliveryRepository deliveries,
            OutboxEventRepository outboxEventRepository,
            WebhookDeliveryClient deliveryClient,
            WebhookRelayProperties relayProperties
    ) {
        this.repository = repository;
        this.deliveries = deliveries;
        this.outboxEventRepository = outboxEventRepository;
        this.deliveryClient = deliveryClient;
        this.relayProperties = relayProperties;
    }

    @Transactional
    public WebhookSubscription create(String tenantId, String targetUrl, String eventTypes) {
        return repository.save(new WebhookSubscription(tenantId, targetUrl, eventTypes, generateSecret()));
    }

    public List<WebhookSubscription> listForTenant(String tenantId) {
        return repository.findByTenantId(tenantId);
    }

    public List<WebhookDelivery> deliveriesForTenant(String tenantId) {
        return deliveries.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    /** A real, immediate retry of one delivery — not just flipping it back to {@code PENDING} for
     * {@link WebhookDeliveryRelay}'s next poll (which may not even be running, since that relay is
     * disabled by default) but attempting the actual signed HTTP delivery synchronously, the same
     * {@link WebhookDeliveryClient} call the relay itself makes. {@code tenantId} ownership is
     * enforced via {@link #require}, so a delivery id from another tenant's subscription 404s
     * rather than silently retrying. Counts toward the same {@code maxAttempts} ceiling a scheduled
     * retry would -- a delivery an operator has already exhausted manual and automatic retries
     * against stays {@code FAILED} rather than being retried forever one click at a time. */
    @Transactional
    public WebhookDelivery retryDelivery(String tenantId, Long deliveryId) {
        WebhookDelivery delivery = deliveries.findById(deliveryId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown webhook delivery: " + deliveryId));
        WebhookSubscription subscription = require(tenantId, delivery.getSubscriptionId());
        OutboxEvent event = outboxEventRepository.findById(delivery.getOutboxEventId())
                .orElseThrow(() -> new EntityNotFoundException("The original event for this delivery no longer exists."));
        try {
            String body = deliveryClient.buildBody(event);
            deliveryClient.deliver(subscription.getTargetUrl(), body, subscription.getSecret());
            delivery.markDelivered();
        } catch (WebhookDeliveryException exception) {
            delivery.markAttemptFailed(exception.getMessage(), relayProperties.getMaxAttempts());
        }
        return deliveries.save(delivery);
    }

    @Transactional
    public void delete(String tenantId, Long subscriptionId) {
        WebhookSubscription subscription = require(tenantId, subscriptionId);
        repository.delete(subscription);
    }

    public WebhookSubscription require(String tenantId, Long subscriptionId) {
        return repository.findByIdAndTenantId(subscriptionId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown webhook subscription: " + subscriptionId));
    }

    /** 256 bits of randomness, base64url-encoded — the same signing-secret shape every real
     * webhook provider (Stripe, GitHub) generates, not a shorter or predictable value. */
    private String generateSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
