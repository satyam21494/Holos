package com.holos.campaign;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/** One row per number in a campaign's dial queue. {@link CampaignDispatcher} claims
 * {@link CampaignTargetStatus#PENDING} rows and dials them; the existing
 * {@code /voice/twilio/status} webhook resolves {@link CampaignTargetStatus#CALLING} rows to
 * {@link CampaignTargetStatus#COMPLETED} once Twilio reports the call finished. */
@Entity
@Table(name = "campaign_target")
public class CampaignTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false, updatable = false)
    private Long campaignId;

    @Column(name = "phone_number", nullable = false, updatable = false, length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CampaignTargetStatus status;

    @Column(name = "call_sid", length = 64)
    private String callSid;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", length = 30)
    private CampaignTargetOutcome outcome;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected CampaignTarget() {
    }

    public CampaignTarget(Long campaignId, String phoneNumber) {
        this.campaignId = Objects.requireNonNull(campaignId, "campaignId");
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "phoneNumber");
        this.status = CampaignTargetStatus.PENDING;
        this.attemptCount = 0;
    }

    public void markCalling(String callSid) {
        this.status = CampaignTargetStatus.CALLING;
        this.callSid = callSid;
        this.attemptCount += 1;
        this.dispatchedAt = Instant.now();
    }

    public void markDialFailed() {
        this.status = CampaignTargetStatus.FAILED;
        this.outcome = CampaignTargetOutcome.FAILED;
        this.attemptCount += 1;
        this.completedAt = Instant.now();
    }

    public void resolve(CampaignTargetOutcome outcome) {
        this.status = CampaignTargetStatus.COMPLETED;
        this.outcome = outcome;
        this.completedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getCampaignId() {
        return campaignId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public CampaignTargetStatus getStatus() {
        return status;
    }

    public String getCallSid() {
        return callSid;
    }

    public CampaignTargetOutcome getOutcome() {
        return outcome;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public Instant getDispatchedAt() {
        return dispatchedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
