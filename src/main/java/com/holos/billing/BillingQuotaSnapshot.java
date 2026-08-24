package com.holos.billing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "billing_quota_snapshot")
public class BillingQuotaSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;
    @Column(name = "period_start", nullable = false, updatable = false)
    private Instant periodStart;
    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;
    @Column(name = "voice_minutes", nullable = false, precision = 18, scale = 6)
    private BigDecimal voiceMinutes = BigDecimal.ZERO;
    @Column(nullable = false, precision = 18, scale = 6)
    private BigDecimal messages = BigDecimal.ZERO;
    @Column(name = "tool_calls", nullable = false, precision = 18, scale = 6)
    private BigDecimal toolCalls = BigDecimal.ZERO;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BillingQuotaSnapshot() {
    }

    public BillingQuotaSnapshot(String tenantId, Instant periodStart, Instant periodEnd) {
        this.tenantId = tenantId;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
    }

    public void update(BigDecimal voiceMinutes, BigDecimal messages, BigDecimal toolCalls) {
        this.voiceMinutes = voiceMinutes;
        this.messages = messages;
        this.toolCalls = toolCalls;
    }

    @PrePersist
    @PreUpdate
    void touch() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public Instant getPeriodStart() { return periodStart; }
    public Instant getPeriodEnd() { return periodEnd; }
    public BigDecimal getVoiceMinutes() { return voiceMinutes; }
    public BigDecimal getMessages() { return messages; }
    public BigDecimal getToolCalls() { return toolCalls; }
    public Instant getUpdatedAt() { return updatedAt; }
}
