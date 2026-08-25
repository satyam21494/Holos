package com.holos.telephony.stream;

import com.holos.voice.VoiceProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Current lifecycle state for one provider media stream, with the last callback evidence retained. */
@Entity
@Table(
        name = "telephony_stream_lifecycle",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_telephony_stream_tenant_provider_stream",
                columnNames = {"tenant_id", "provider", "stream_id"}
        )
)
public class TelephonyStreamLifecycle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lifecycle_id", nullable = false, unique = true, updatable = false, length = 80)
    private String lifecycleId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "session_id", nullable = false, length = 120)
    private String sessionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private VoiceProvider provider;

    @Column(name = "stream_id", nullable = false, updatable = false, length = 160)
    private String streamId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StreamLifecycleStatus status;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "duration_millis")
    private Long durationMillis;

    @Column(length = 500)
    private String reason;

    @Column(name = "provider_event_id", length = 160)
    private String providerEventId;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    @Column(name = "callback_count", nullable = false)
    private int callbackCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TelephonyStreamLifecycle() {
    }

    public TelephonyStreamLifecycle(
            String tenantId,
            String sessionId,
            VoiceProvider provider,
            String streamId,
            StreamLifecycleStatus status,
            Instant occurredAt,
            Long durationMillis,
            String reason,
            String providerEventId
    ) {
        this.lifecycleId = "stream_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.streamId = Objects.requireNonNull(streamId, "streamId");
        this.status = Objects.requireNonNull(status, "status");
        this.lastEventAt = Objects.requireNonNull(occurredAt, "occurredAt");
        this.callbackCount = 1;
        this.providerEventId = clean(providerEventId);
        this.reason = clean(reason);
        if (status == StreamLifecycleStatus.STARTED) {
            this.startedAt = occurredAt;
        } else {
            this.endedAt = occurredAt;
            this.durationMillis = durationMillis;
            if (durationMillis != null && durationMillis > 0) {
                this.startedAt = occurredAt.minusMillis(durationMillis);
            }
        }
    }

    /** Applies a callback without allowing a terminal stream to be reopened or regressed. */
    public boolean applyCallback(
            StreamLifecycleStatus nextStatus,
            Instant occurredAt,
            Long suppliedDurationMillis,
            String callbackReason,
            String callbackProviderEventId
    ) {
        Objects.requireNonNull(nextStatus, "nextStatus");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (isTerminal() && nextStatus != status) {
            return false;
        }
        if (nextStatus == StreamLifecycleStatus.STARTED) {
            if (startedAt == null) {
                startedAt = occurredAt;
            }
        } else {
            if (startedAt == null && suppliedDurationMillis != null && suppliedDurationMillis > 0) {
                startedAt = occurredAt.minusMillis(suppliedDurationMillis);
            }
            endedAt = occurredAt;
            durationMillis = suppliedDurationMillis != null
                    ? suppliedDurationMillis
                    : derivedDurationMillis(occurredAt);
        }
        status = nextStatus;
        lastEventAt = occurredAt;
        callbackCount++;
        reason = clean(callbackReason) == null ? reason : clean(callbackReason);
        providerEventId = clean(callbackProviderEventId) == null ? providerEventId : clean(callbackProviderEventId);
        return true;
    }

    public boolean isTerminal() {
        return status == StreamLifecycleStatus.STOPPED || status == StreamLifecycleStatus.FAILED;
    }

    private Long derivedDurationMillis(Instant end) {
        return startedAt == null ? null : Math.max(0, Duration.between(startedAt, end).toMillis());
    }

    private static String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().substring(0, Math.min(500, value.trim().length()));
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = createdAt == null ? now : createdAt;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getLifecycleId() { return lifecycleId; }
    public String getTenantId() { return tenantId; }
    public String getSessionId() { return sessionId; }
    public VoiceProvider getProvider() { return provider; }
    public String getStreamId() { return streamId; }
    public StreamLifecycleStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public Long getDurationMillis() { return durationMillis; }
    public String getReason() { return reason; }
    public String getProviderEventId() { return providerEventId; }
    public Instant getLastEventAt() { return lastEventAt; }
    public int getCallbackCount() { return callbackCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
