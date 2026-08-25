package com.holos.provider.sms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_fraud_event")
public class SmsFraudEvent {
    @Id @Column(length = 80) private String eventId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 40) private String toPhoneNumber;
    @Column(nullable = false, length = 20) private String decision;
    @Column(nullable = false, length = 240) private String reason;
    @Column(nullable = false, length = 128) private String fingerprint;
    @Column(nullable = false) private Instant createdAt;
    protected SmsFraudEvent() { }
    public SmsFraudEvent(String tenantId, String toPhoneNumber, String decision, String reason, String fingerprint) {
        this.eventId = "risk_" + UUID.randomUUID(); this.tenantId = tenantId; this.toPhoneNumber = toPhoneNumber;
        this.decision = decision; this.reason = reason; this.fingerprint = fingerprint; this.createdAt = Instant.now();
    }
    public String getEventId() { return eventId; } public String getTenantId() { return tenantId; }
    public String getToPhoneNumber() { return toPhoneNumber; } public String getDecision() { return decision; }
    public String getReason() { return reason; } public String getFingerprint() { return fingerprint; }
    public Instant getCreatedAt() { return createdAt; }
}
