package com.holos.webhook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/**
 * One row per (outbox event, matching subscription) pair — the fan-out {@code WebhookDeliveryRelay}
 * creates once an event is considered, and the delivery attempt/retry state from there. Terminal
 * only at {@link WebhookDeliveryStatus#DELIVERED} or {@link WebhookDeliveryStatus#FAILED} after
 * {@code maxAttempts}; anything short of that stays {@link WebhookDeliveryStatus#PENDING} for the
 * relay's next poll, the same "keep retrying until a real limit" shape {@code OutboxEvent.markFailed}
 * already established for the Kafka relay.
 */
@Entity
@Table(name = "webhook_delivery")
public class WebhookDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subscription_id", nullable = false, updatable = false)
    private Long subscriptionId;

    @Column(name = "outbox_event_id", nullable = false, updatable = false)
    private Long outboxEventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WebhookDeliveryStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_attempt_at")
    private Instant lastAttemptAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    protected WebhookDelivery() {
    }

    public WebhookDelivery(Long subscriptionId, Long outboxEventId) {
        this.subscriptionId = Objects.requireNonNull(subscriptionId, "subscriptionId");
        this.outboxEventId = Objects.requireNonNull(outboxEventId, "outboxEventId");
        this.status = WebhookDeliveryStatus.PENDING;
        this.attempts = 0;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void markDelivered() {
        this.attempts++;
        this.status = WebhookDeliveryStatus.DELIVERED;
        this.lastAttemptAt = Instant.now();
        this.deliveredAt = this.lastAttemptAt;
        this.lastError = null;
    }

    public void markAttemptFailed(String error, int maxAttempts) {
        this.attempts++;
        this.lastAttemptAt = Instant.now();
        this.lastError = error == null ? "Unknown delivery failure" : error.length() > 1000 ? error.substring(0, 1000) : error;
        this.status = this.attempts >= maxAttempts ? WebhookDeliveryStatus.FAILED : WebhookDeliveryStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public Long getSubscriptionId() {
        return subscriptionId;
    }

    public Long getOutboxEventId() {
        return outboxEventId;
    }

    public WebhookDeliveryStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastAttemptAt() {
        return lastAttemptAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public String getLastError() {
        return lastError;
    }
}
