package com.holos.otp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "otp_fraud_event")
public class OtpFraudEvent {
    @Id @Column(length = 80) private String eventId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 128) private String destinationHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private OtpChannel channel;
    @Column(nullable = false, length = 20) private String decision;
    @Column(nullable = false, length = 240) private String reason;
    @Column(nullable = false) private Instant createdAt;
    protected OtpFraudEvent() { }
    public OtpFraudEvent(String tenantId, String destinationHash, OtpChannel channel, String decision, String reason) { this.eventId = "otprisk_" + UUID.randomUUID(); this.tenantId = tenantId; this.destinationHash = destinationHash; this.channel = channel; this.decision = decision; this.reason = reason; this.createdAt = Instant.now(); }
    public String getEventId() { return eventId; } public String getTenantId() { return tenantId; } public String getDestinationHash() { return destinationHash; }
    public OtpChannel getChannel() { return channel; } public String getDecision() { return decision; } public String getReason() { return reason; } public Instant getCreatedAt() { return createdAt; }
}
