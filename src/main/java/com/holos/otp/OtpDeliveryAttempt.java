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
@Table(name = "otp_delivery_attempt")
public class OtpDeliveryAttempt {
    @Id @Column(length = 80) private String attemptId;
    @Column(nullable = false, length = 80) private String challengeId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private OtpChannel channel;
    @Column(nullable = false, length = 80) private String maskedDestination;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private OtpDeliveryStatus status;
    @Column(length = 180) private String providerMessageId;
    @Column(length = 80) private String errorCode;
    @Column(length = 500) private String errorMessage;
    @Column(nullable = false) private Instant createdAt;
    protected OtpDeliveryAttempt() { }
    public OtpDeliveryAttempt(String challengeId, String tenantId, OtpChannel channel, String maskedDestination) { this.attemptId = "otpdel_" + UUID.randomUUID(); this.challengeId = challengeId; this.tenantId = tenantId; this.channel = channel; this.maskedDestination = maskedDestination; this.status = OtpDeliveryStatus.QUEUED; this.createdAt = Instant.now(); }
    public void accepted(String providerMessageId) { status = OtpDeliveryStatus.ACCEPTED; this.providerMessageId = providerMessageId; }
    public void failed(String code, String message) { status = OtpDeliveryStatus.FAILED; errorCode = code; errorMessage = message == null ? "Provider rejected the OTP" : message.substring(0, Math.min(500, message.length())); }
    public void blocked(String reason) { status = OtpDeliveryStatus.BLOCKED; errorCode = "FRAUD_SHIELD"; errorMessage = reason; }
    public String getAttemptId() { return attemptId; } public String getChallengeId() { return challengeId; } public String getTenantId() { return tenantId; }
    public OtpChannel getChannel() { return channel; } public String getMaskedDestination() { return maskedDestination; }
    public OtpDeliveryStatus getStatus() { return status; } public String getProviderMessageId() { return providerMessageId; }
    public String getErrorCode() { return errorCode; } public String getErrorMessage() { return errorMessage; } public Instant getCreatedAt() { return createdAt; }
}
