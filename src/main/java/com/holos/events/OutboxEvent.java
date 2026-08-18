package com.holos.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 80)
    private String eventId;

    @Column(nullable = false, updatable = false, length = 120)
    private String type;

    @Column(nullable = false, updatable = false, length = 120)
    private String aggregateId;

    @Column(nullable = false, length = 4000, updatable = false)
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OutboxEventStatus status;

    @Column(nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private int publishAttempts;

    @Column
    private Instant publishedAt;

    @Column
    private Instant failedAt;

    @Column(length = 1000)
    private String failureReason;

    @Column(name = "tenant_id", updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, updatable = false, length = 64)
    private String immutableHash;

    /**
     * Independent of {@link #status}/{@link #publishAttempts} on purpose — see the migration that
     * added this column. {@code null} means not yet synced to ClickHouse; non-null is the sync
     * timestamp. There is no separate "failed" state: a sync failure simply leaves this
     * {@code null} and the row is retried on {@code ClickHouseOutboxRelay}'s next scheduled poll,
     * indefinitely — an analytics sink has a different failure tolerance than the audit-critical
     * Kafka topic {@link #markFailed} exists for, so there is no dead-lettering here.
     */
    @Column
    private Instant clickhouseSyncedAt;

    /** A third, independent cursor over this same table, added for {@code WebhookDeliveryRelay} —
     * exactly the same reasoning as {@link #clickhouseSyncedAt}'s own javadoc: webhook fan-out is a
     * third destination with its own progress to track, not something that can share a cursor with
     * either the Kafka relay's {@link #status} or ClickHouse's own timestamp. {@code null} means
     * "not yet considered for webhook fan-out"; non-null means it was considered, regardless of
     * whether it matched zero, one, or many subscriptions — {@code WebhookDelivery} rows track the
     * per-subscription outcome from there. */
    @Column
    private Instant webhookFannedOutAt;

    protected OutboxEvent() {
    }

    public OutboxEvent(String type, String aggregateId, Instant occurredAt, String payloadJson) {
        this(type, aggregateId, null, occurredAt, payloadJson);
    }

    public OutboxEvent(
            String type,
            String aggregateId,
            String tenantId,
            Instant occurredAt,
            String payloadJson
    ) {
        this.eventId = "evt_" + UUID.randomUUID();
        this.type = Objects.requireNonNull(type);
        this.aggregateId = Objects.requireNonNull(aggregateId);
        this.tenantId = tenantId;
        this.occurredAt = Objects.requireNonNull(occurredAt);
        this.payloadJson = Objects.requireNonNull(payloadJson);
        this.status = OutboxEventStatus.PENDING;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
        // Tenant is part of the tamper-evident hash so an audit record cannot be re-attributed
        // to a different tenant without detection.
        this.immutableHash = sha256(
                eventId + "|" + type + "|" + aggregateId + "|" + tenantId
                        + "|" + occurredAt + "|" + payloadJson
        );
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public String getType() {
        return type;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public OutboxEventStatus getStatus() {
        return status;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getPublishAttempts() {
        return publishAttempts;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getFailedAt() {
        return failedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public String getImmutableHash() {
        return immutableHash;
    }

    public Instant getClickhouseSyncedAt() {
        return clickhouseSyncedAt;
    }

    public void markClickHouseSynced(Instant syncedAt) {
        this.clickhouseSyncedAt = Objects.requireNonNull(syncedAt, "syncedAt");
    }

    public Instant getWebhookFannedOutAt() {
        return webhookFannedOutAt;
    }

    public void markWebhookFannedOut(Instant fannedOutAt) {
        this.webhookFannedOutAt = Objects.requireNonNull(fannedOutAt, "fannedOutAt");
    }

    public void markPublished() {
        this.status = OutboxEventStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.failureReason = null;
    }

    public void markFailed(String failureReason, int maxAttempts) {
        this.publishAttempts++;
        this.status = OutboxEventStatus.FAILED;
        this.failedAt = Instant.now();
        this.failureReason = sanitizeFailureReason(failureReason);
        if (this.publishAttempts < maxAttempts) {
            this.status = OutboxEventStatus.PENDING;
        }
    }

    private String sanitizeFailureReason(String failureReason) {
        if (failureReason == null || failureReason.isBlank()) {
            return "Unknown Kafka publish failure";
        }
        return failureReason.length() <= 1000 ? failureReason : failureReason.substring(0, 1000);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
