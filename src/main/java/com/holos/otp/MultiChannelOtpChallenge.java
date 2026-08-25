package com.holos.otp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "otp_challenge")
public class MultiChannelOtpChallenge {
    @Id @Column(length = 80) private String challengeId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(length = 120) private String subjectId;
    @Column(length = 120) private String sessionId;
    @Column(nullable = false, length = 120) private String purpose;
    @Column(nullable = false, length = 128) private String secretHash;
    @Column(nullable = false, length = 128) private String destinationHash;
    @Column(nullable = false, length = 80) private String maskedDestination;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OtpChallengeStatus status;
    @Column(nullable = false) private int attempts;
    @Column(nullable = false) private int maxAttempts;
    @Column(nullable = false) private boolean autofillEnabled;
    @Column(nullable = false) private Instant expiresAt;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;

    protected MultiChannelOtpChallenge() { }
    public MultiChannelOtpChallenge(String tenantId, String subjectId, String sessionId, String purpose,
                                    String secretHash, String destinationHash, String maskedDestination,
                                    Instant expiresAt, int maxAttempts, boolean autofillEnabled) {
        this.challengeId = "otp_" + UUID.randomUUID(); this.tenantId = tenantId; this.subjectId = subjectId;
        this.sessionId = sessionId; this.purpose = purpose; this.secretHash = secretHash; this.destinationHash = destinationHash;
        this.maskedDestination = maskedDestination; this.status = OtpChallengeStatus.CREATED; this.expiresAt = expiresAt;
        this.maxAttempts = maxAttempts; this.autofillEnabled = autofillEnabled; this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void deliveryResult(boolean anyAccepted, boolean anyFailed, boolean anyBlocked) {
        status = anyAccepted
                ? (anyFailed || anyBlocked ? OtpChallengeStatus.PARTIALLY_SENT : OtpChallengeStatus.SENT)
                : (anyBlocked ? OtpChallengeStatus.BLOCKED : OtpChallengeStatus.FAILED);
    }
    public boolean isExpired(Instant now) { return !now.isBefore(expiresAt); }
    public boolean canVerify() { return status == OtpChallengeStatus.SENT || status == OtpChallengeStatus.PARTIALLY_SENT; }
    public void expire() { status = OtpChallengeStatus.EXPIRED; }
    public void verify() { status = OtpChallengeStatus.VERIFIED; }
    public boolean invalidAttempt() { attempts++; if (attempts >= maxAttempts) { status = OtpChallengeStatus.LOCKED; return true; } return false; }
    public String getChallengeId() { return challengeId; } public String getTenantId() { return tenantId; }
    public String getSubjectId() { return subjectId; } public String getSessionId() { return sessionId; }
    public String getPurpose() { return purpose; } public String getSecretHash() { return secretHash; }
    public String getDestinationHash() { return destinationHash; } public String getMaskedDestination() { return maskedDestination; }
    public OtpChallengeStatus getStatus() { return status; } public int getAttempts() { return attempts; }
    public int getMaxAttempts() { return maxAttempts; } public boolean isAutofillEnabled() { return autofillEnabled; }
    public Instant getExpiresAt() { return expiresAt; } public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
}
