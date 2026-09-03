package com.holos.sessions;

import com.holos.auth.AuthenticationMethod;
import com.holos.auth.AuthenticationStatus;
import com.holos.domain.CallIntent;
import com.holos.domain.CallSession;
import com.holos.domain.CallSessionSnapshot;
import com.holos.domain.CustomerVerification;
import com.holos.domain.EscalationReason;
import com.holos.monitoring.LiveToolCall;
import com.holos.monitoring.OperatorState;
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
import java.time.Instant;

@Entity
@Table(name = "call_sessions")
public class CallSessionRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String sessionId;

    @Column(nullable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 80)
    private String callerPhoneNumber;

    @Column(nullable = false, length = 120)
    private String customerId;

    @Column(length = 80)
    private String authenticationSessionId;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AuthenticationStatus authenticationStatus;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AuthenticationMethod requiredAuthenticationMethod;

    @Column(length = 80)
    private String maskedOtpDestination;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CustomerVerification verification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CallIntent currentIntent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CallSessionStatus status;

    @Column(nullable = false)
    private boolean escalationRequired;

    @Enumerated(EnumType.STRING)
    @Column(length = 60)
    private EscalationReason escalationReason;

    @Column
    private int verificationAttempts;

    @Column(length = 1200)
    private String pendingWorkflowInput;

    @Column(length = 120)
    private String lastToolName;

    @Column(length = 120)
    private String lastToolReference;

    @Column(name = "agent_version_id", length = 80)
    private String agentVersionId;

    @Column(nullable = false)
    private double confidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "operator_state", nullable = false, length = 30)
    private OperatorState operatorState;

    @Column(length = 120)
    private String operatorUser;

    @Column
    private Instant operatorUpdatedAt;

    @Column(length = 80)
    private String handoffTarget;

    @Column
    private Instant handoffRequestedAt;

    @Column(nullable = false)
    private boolean consentPrompted;

    @Column
    private Instant consentPromptedAt;

    @Column(nullable = false)
    private boolean recordingConsentCaptured;

    @Column
    private Instant recordingConsentCapturedAt;

    @Column
    private Instant retentionUntil;

    @Column(nullable = false)
    private boolean legalHold;

    @Column(name = "legal_hold_reason", length = 500)
    private String legalHoldReason;

    @Column(name = "legal_hold_set_at")
    private Instant legalHoldSetAt;

    @Column(name = "legal_hold_set_by", length = 120)
    private String legalHoldSetBy;

    @Column(name = "legal_hold_released_at")
    private Instant legalHoldReleasedAt;

    @Column(name = "legal_hold_released_by", length = 120)
    private String legalHoldReleasedBy;

    @Column
    private Instant exportRequestedAt;

    @Column
    private Instant deletionRequestedAt;

    @Column(nullable = false)
    private Instant startedAt;

    @Column
    private Instant endedAt;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected CallSessionRecord() {
    }

    public static CallSessionRecord from(CallSession session, CallSessionStatus status, Instant endedAt) {
        CallSessionRecord record = new CallSessionRecord();
        record.sessionId = session.getSessionId();
        record.tenantId = session.getTenantId();
        record.startedAt = session.getStartedAt();
        record.createdAt = Instant.now();
        record.apply(session, status, endedAt);
        return record;
    }

    public void apply(CallSession session, CallSessionStatus status, Instant endedAt) {
        this.callerPhoneNumber = session.getCallerPhoneNumber();
        this.tenantId = session.getTenantId();
        this.customerId = session.getCustomerId();
        this.authenticationSessionId = session.getAuthenticationSessionId();
        this.authenticationStatus = session.getAuthenticationStatus();
        this.requiredAuthenticationMethod = session.getRequiredAuthenticationMethod();
        this.maskedOtpDestination = session.getMaskedOtpDestination();
        this.verification = session.getVerification();
        this.currentIntent = session.getCurrentIntent();
        this.status = status;
        this.escalationRequired = session.isEscalationRequired();
        this.escalationReason = session.getEscalationReason();
        this.verificationAttempts = session.getVerificationAttempts();
        this.pendingWorkflowInput = session.getPendingWorkflowInput();
        this.lastToolName = session.getLastToolName();
        this.lastToolReference = session.getLastToolReference();
        this.confidence = session.getConfidence();
        this.operatorState = session.getOperatorState();
        this.operatorUser = session.getOperatorUser();
        this.operatorUpdatedAt = session.getOperatorUpdatedAt();
        // Monotonic like consentPrompted above, for the same reason: a session rebuilt from
        // persistence doesn't carry agentVersionId (see CallSession's own javadoc), so a later
        // apply() call must not overwrite an already-recorded value with null.
        this.agentVersionId = session.getAgentVersionId() != null ? session.getAgentVersionId() : this.agentVersionId;
        this.handoffTarget = session.isEscalationRequired() ? "human_support" : null;
        this.handoffRequestedAt = session.isEscalationRequired() && this.handoffRequestedAt == null ? Instant.now() : this.handoffRequestedAt;
        // Monotonic, never fabricated: true once CallSession itself reports the real thing happened
        // (the disclosure was actually returned to the caller / the media stream actually connected
        // past it), and stays true afterward even if a later apply() call sees a session object that
        // doesn't carry the flag (e.g. one rebuilt from persistence -- see CallSession's own javadoc
        // on why these two fields aren't carried through restore). Previously hardcoded to true
        // unconditionally regardless of whether either had actually happened -- see
        // docs/dpdp-cert-in-readiness.md's "fix consent rubber-stamping" finding.
        this.consentPrompted = this.consentPrompted || session.isConsentDisclosed();
        if (this.consentPrompted && this.consentPromptedAt == null) {
            this.consentPromptedAt = Instant.now();
        }
        this.recordingConsentCaptured = this.recordingConsentCaptured || session.isRecordingProceeded();
        if (this.recordingConsentCaptured && this.recordingConsentCapturedAt == null) {
            this.recordingConsentCapturedAt = Instant.now();
        }
        this.endedAt = endedAt;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = this.createdAt == null ? now : this.createdAt;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getCallerPhoneNumber() {
        return callerPhoneNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public CallIntent getCurrentIntent() {
        return currentIntent;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /** Not yet surfaced on {@link com.holos.domain.CallSessionSnapshot}/the dashboard -- this is
     * the persistence half of the Stage 4 "by agent" QA-sampling gap, not the reporting half;
     * extending the snapshot/dashboard layer to display it is separate, later work. */
    public String getAgentVersionId() {
        return agentVersionId;
    }

    public CallSessionStatus getStatus() {
        return status;
    }

    public CustomerVerification getVerification() {
        return verification;
    }

    public double getConfidence() {
        return confidence;
    }

    public CallSessionSnapshot toSnapshot() {
        return new CallSessionSnapshot(
                sessionId,
                tenantId,
                callerPhoneNumber,
                customerId,
                startedAt,
                endedAt,
                currentIntent,
                escalationRequired,
                escalationReason,
                lastToolName,
                lastToolReference
        );
    }

    public boolean isEscalationRequired() {
        return escalationRequired;
    }

    public boolean isRecordingConsentCaptured() {
        return recordingConsentCaptured;
    }

    public boolean isLegalHold() {
        return legalHold;
    }

    public String getLegalHoldReason() {
        return legalHoldReason;
    }

    public Instant getLegalHoldSetAt() {
        return legalHoldSetAt;
    }

    public String getLegalHoldSetBy() {
        return legalHoldSetBy;
    }

    public Instant getLegalHoldReleasedAt() {
        return legalHoldReleasedAt;
    }

    public String getLegalHoldReleasedBy() {
        return legalHoldReleasedBy;
    }

    public Instant getExportRequestedAt() {
        return exportRequestedAt;
    }

    public Instant getDeletionRequestedAt() {
        return deletionRequestedAt;
    }

    /**
     * Found while wiring real deletion fulfillment (D2 in {@code docs/production-launch-roadmap.md}):
     * {@code legalHold} had a getter and a real consumer ({@link #markDeletionRequested}'s own
     * refusal check) but no way to ever become {@code true} anywhere in this codebase — the
     * refusal path existed but could never actually trigger. This is that missing half, with the
     * audit trail a real legal-hold workflow needs: who placed it, when, and why — the same
     * "derive the actor from the real authenticated principal, never trust a client-supplied
     * field for it" discipline {@code AuthenticatedActor} already establishes for agent-version
     * promotion and live-call takeover.
     *
     * <p>Idempotent on an already-held session: re-placing a hold updates the reason but does not
     * clear a prior release record, so the full place → release → place-again history keeps
     * making sense on read rather than a second hold silently erasing evidence of the first.
     */
    public void placeLegalHold(String reason, String actor, Instant at) {
        this.legalHold = true;
        this.legalHoldReason = reason;
        this.legalHoldSetAt = at;
        this.legalHoldSetBy = actor;
    }

    /** The other half — holds aren't permanent; an investigation ends, a dispute resolves, and a
     * session that was refusing deletion needs a real, audited way to stop doing that again. */
    public void releaseLegalHold(String actor, Instant at) {
        this.legalHold = false;
        this.legalHoldReleasedAt = at;
        this.legalHoldReleasedBy = actor;
    }

    public void applyRetentionUntil(Instant retentionUntil) {
        if (this.retentionUntil == null) {
            this.retentionUntil = retentionUntil;
        }
    }

    public void markExportRequested(Instant requestedAt) {
        this.exportRequestedAt = requestedAt;
    }

    public boolean markDeletionRequested(Instant requestedAt) {
        if (legalHold) {
            return false;
        }
        this.deletionRequestedAt = requestedAt;
        return true;
    }

    /** The actual fulfillment half of a deletion request — {@link #markDeletionRequested} alone
     * only timestamps that a request was received, which is what {@code ComplianceService} did
     * before this existed (a real, previously-open gap: D2 in {@code docs/production-launch-roadmap.md}).
     * Called only after {@code markDeletionRequested} returns {@code true} (never on a legal-hold
     * session). {@code callerPhoneNumber}/{@code customerId} are {@code nullable = false} columns,
     * so this overwrites them with a fixed tombstone rather than nulling them — irreversible, but
     * the row itself (and its id, timestamps, and outcome fields) survives, matching the same
     * "erase the personal data, keep the audit trail" shape {@code CallTranscriptEntry#redact}
     * uses for the same reason. */
    public void redactPii() {
        this.callerPhoneNumber = "[DELETED]";
        this.customerId = "[DELETED]";
    }

    public CallSession toCallSession(PersistedCallSessionState state) {
        return toCallSession(state, java.util.List.of());
    }

    public CallSession toCallSession(PersistedCallSessionState state, java.util.List<LiveToolCall> toolCalls) {
        return CallSession.restore(
                sessionId,
                callerPhoneNumber,
                tenantId,
                startedAt,
                customerId,
                authenticationSessionId,
                authenticationStatus,
                requiredAuthenticationMethod,
                maskedOtpDestination,
                verification,
                currentIntent,
                escalationRequired,
                escalationReason,
                verificationAttempts,
                pendingWorkflowInput,
                lastToolName,
                lastToolReference,
                state == null ? java.util.List.of() : state.redactedTranscript(),
                state == null ? java.util.List.of() : state.memoryFacts(),
                confidence,
                operatorState,
                operatorState == OperatorState.TAKEOVER_REQUESTED
                        || operatorState == OperatorState.TRANSFER_REQUESTED,
                operatorUser,
                operatorUpdatedAt,
                toolCalls
        );
    }
}
