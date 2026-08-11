package com.bankvoiceagent.auth;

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
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "customer_authentication_sessions")
public class CustomerAuthenticationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 80)
    private String authenticationId;

    @Column(nullable = false, unique = true, updatable = false, length = 120)
    private String callSessionId;

    @Column(nullable = false, updatable = false, length = 120)
    private String customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private KycStatus kycStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RiskLevel riskLevel;

    @Column(length = 80)
    private String riskReasonCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuthenticationMethod requiredMethod;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AuthenticationMethod verifiedMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuthenticationStatus status;

    @Column(length = 120)
    private String otpChallengeId;

    @Column(length = 80)
    private String maskedOtpDestination;

    private Instant otpExpiresAt;

    @Column(nullable = false)
    private int failedAttempts;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected CustomerAuthenticationSession() {
    }

    public CustomerAuthenticationSession(
            String callSessionId,
            CustomerIdentity identity,
            RiskAssessment risk,
            AuthenticationMethod requiredMethod,
            Instant expiresAt
    ) {
        this.authenticationId = "auth_" + UUID.randomUUID();
        this.callSessionId = Objects.requireNonNull(callSessionId);
        this.customerId = Objects.requireNonNull(identity.customerId());
        this.kycStatus = Objects.requireNonNull(identity.kycStatus());
        this.riskLevel = Objects.requireNonNull(risk.level());
        this.riskReasonCode = risk.reasonCode();
        this.requiredMethod = Objects.requireNonNull(requiredMethod);
        this.maskedOtpDestination = identity.maskedOtpDestination();
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.status = switch (requiredMethod) {
            case OTP -> AuthenticationStatus.OTP_REQUIRED;
            case VOICE_BIOMETRIC -> AuthenticationStatus.BIOMETRIC_REQUIRED;
            case HUMAN -> AuthenticationStatus.ESCALATED;
        };
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getAuthenticationId() {
        return authenticationId;
    }

    public String getCallSessionId() {
        return callSessionId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public KycStatus getKycStatus() {
        return kycStatus;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public String getRiskReasonCode() {
        return riskReasonCode;
    }

    public AuthenticationMethod getRequiredMethod() {
        return requiredMethod;
    }

    public AuthenticationMethod getVerifiedMethod() {
        return verifiedMethod;
    }

    public AuthenticationStatus getStatus() {
        return status;
    }

    public String getOtpChallengeId() {
        return otpChallengeId;
    }

    public String getMaskedOtpDestination() {
        return maskedOtpDestination;
    }

    public Instant getOtpExpiresAt() {
        return otpExpiresAt;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markOtpSent(OtpChallenge challenge) {
        this.requiredMethod = AuthenticationMethod.OTP;
        this.otpChallengeId = Objects.requireNonNull(challenge.challengeId());
        this.maskedOtpDestination = challenge.maskedDestination();
        this.otpExpiresAt = challenge.expiresAt();
        this.status = AuthenticationStatus.OTP_SENT;
    }

    public void markVerified(AuthenticationMethod method) {
        this.verifiedMethod = method;
        this.status = AuthenticationStatus.VERIFIED;
        this.otpChallengeId = null;
        this.otpExpiresAt = null;
    }

    public void markFailedAttempt(boolean exhausted) {
        this.failedAttempts++;
        if (exhausted) {
            this.status = AuthenticationStatus.FAILED;
            this.otpChallengeId = null;
            this.otpExpiresAt = null;
        }
    }

    public void markExpired() {
        this.status = AuthenticationStatus.EXPIRED;
        this.otpChallengeId = null;
        this.otpExpiresAt = null;
    }

    public boolean isSessionExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isOtpExpired(Instant now) {
        return otpExpiresAt == null || !now.isBefore(otpExpiresAt);
    }

    public boolean isVerifiedFor(
            String expectedCustomerId,
            String expectedCallSessionId,
            Instant now
    ) {
        return status == AuthenticationStatus.VERIFIED
                && customerId.equals(expectedCustomerId)
                && callSessionId.equals(expectedCallSessionId)
                && !isSessionExpired(now);
    }
}
