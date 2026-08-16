package com.holos.metering;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * The persisted, append-only row for one {@link UsageEvent}.
 *
 * <p>This is the local source of truth for billing, independent of whether an external metering
 * provider is configured. A tenant with only the mock {@link MeteringPort} still gets a complete,
 * queryable ledger — the port controls forwarding to an external platform, not whether usage is
 * recorded at all.
 */
@Entity
@Table(name = "usage_ledger")
public class UsageLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "call_id", nullable = false, updatable = false, length = 120)
    private String callId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 40)
    private UsageComponent component;

    @Column(nullable = false, updatable = false, precision = 18, scale = 6)
    private BigDecimal quantity;

    @Column(nullable = false, updatable = false, length = 20)
    private String unit;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected UsageLedgerEntry() {
    }

    public UsageLedgerEntry(UsageEvent event) {
        this.tenantId = Objects.requireNonNull(event.tenantId());
        this.callId = Objects.requireNonNull(event.callId());
        this.component = Objects.requireNonNull(event.component());
        this.quantity = Objects.requireNonNull(event.quantity());
        this.unit = Objects.requireNonNull(event.unit());
        this.occurredAt = Objects.requireNonNull(event.occurredAt());
    }

    @PrePersist
    void prePersist() {
        this.recordedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCallId() {
        return callId;
    }

    public UsageComponent getComponent() {
        return component;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
