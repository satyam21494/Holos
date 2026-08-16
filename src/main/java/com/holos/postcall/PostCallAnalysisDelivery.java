package com.holos.postcall;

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
import java.util.UUID;

/**
 * One durable, retryable attempt to deliver a {@link PostCallAnalysisResult} to a tenant's
 * configured webhook. Deliberately its own table rather than reusing {@code outbox_events} — a
 * different destination (a tenant webhook, not Kafka) needs its own retry bookkeeping — but the
 * {@code status}/{@code attempts}/{@code lastError} shape mirrors {@code OutboxEvent}'s
 * {@code status}/{@code publishAttempts}/{@code failureReason} exactly, since the retry discipline
 * already proven there is the discipline this needs too.
 */
@Entity
@Table(name = "post_call_analysis_delivery")
public class PostCallAnalysisDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "delivery_id", nullable = false, unique = true, updatable = false, length = 80)
    private String deliveryId;

    @Column(name = "result_id", nullable = false, updatable = false, length = 80)
    private String resultId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "webhook_url", nullable = false, updatable = false, length = 1000)
    private String webhookUrl;

    @Column(name = "payload_json", nullable = false, updatable = false, length = 8000)
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PostCallAnalysisDeliveryStatus status;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    protected PostCallAnalysisDelivery() {
    }

    public PostCallAnalysisDelivery(String resultId, String tenantId, String webhookUrl, String payloadJson) {
        this.deliveryId = "pcad_" + UUID.randomUUID();
        this.resultId = Objects.requireNonNull(resultId, "resultId");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.webhookUrl = Objects.requireNonNull(webhookUrl, "webhookUrl");
        this.payloadJson = Objects.requireNonNull(payloadJson, "payloadJson");
        this.status = PostCallAnalysisDeliveryStatus.PENDING;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void markDelivered() {
        this.status = PostCallAnalysisDeliveryStatus.DELIVERED;
        this.deliveredAt = Instant.now();
        this.lastError = null;
    }

    /** Stays {@code PENDING} (so the relay retries it) until {@code attempts} reaches {@code maxAttempts}. */
    public void markFailed(String error, int maxAttempts) {
        this.attempts++;
        this.status = PostCallAnalysisDeliveryStatus.FAILED;
        this.lastError = sanitize(error);
        if (this.attempts < maxAttempts) {
            this.status = PostCallAnalysisDeliveryStatus.PENDING;
        }
    }

    private String sanitize(String error) {
        if (error == null || error.isBlank()) {
            return "Unknown delivery failure";
        }
        return error.length() <= 1000 ? error : error.substring(0, 1000);
    }

    public Long getId() {
        return id;
    }

    public String getDeliveryId() {
        return deliveryId;
    }

    public String getResultId() {
        return resultId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public PostCallAnalysisDeliveryStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }
}
