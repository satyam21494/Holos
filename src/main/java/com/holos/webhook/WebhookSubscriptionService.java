package com.holos.webhook;

import jakarta.persistence.EntityNotFoundException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookSubscriptionService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final WebhookSubscriptionRepository repository;
    private final WebhookDeliveryRepository deliveries;

    public WebhookSubscriptionService(WebhookSubscriptionRepository repository, WebhookDeliveryRepository deliveries) {
        this.repository = repository;
        this.deliveries = deliveries;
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
