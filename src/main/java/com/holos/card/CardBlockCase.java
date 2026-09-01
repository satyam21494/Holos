package com.holos.card;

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
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "card_block_cases")
public class CardBlockCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 80)
    private String caseId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 120)
    private String customerId;

    @Column(length = 120)
    private String callSessionId;

    @Column(length = 80)
    private String authenticationSessionId;

    @Column(nullable = false, length = 280)
    private String reason;

    @Column(length = 40)
    private String maskedCardReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CardBlockStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected CardBlockCase() {
    }

    public CardBlockCase(
            String customerId,
            String callSessionId,
            String authenticationSessionId,
            String reason
    ) {
        this.caseId = "cb_" + UUID.randomUUID();
        this.customerId = Objects.requireNonNull(customerId);
        this.callSessionId = callSessionId;
        this.authenticationSessionId = authenticationSessionId;
        this.reason = Objects.requireNonNull(reason);
        this.status = CardBlockStatus.REQUESTED;
    }

    public CardBlockCase(String customerId, String callSessionId, String reason) {
        this(customerId, callSessionId, null, reason);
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

    public Long getId() {
        return id;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getTenantId() {
        return tenantId;
    }

    /**
     * Assigned by the workflow service from trusted tenant context before the row is persisted.
     * The column is NOT NULL, so a workflow that forgets to assign a tenant fails loudly rather
     * than writing an unattributed row.
     */
    public void assignTenant(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getCallSessionId() {
        return callSessionId;
    }

    public String getAuthenticationSessionId() {
        return authenticationSessionId;
    }

    public String getReason() {
        return reason;
    }

    public String getMaskedCardReference() {
        return maskedCardReference;
    }

    public CardBlockStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markVerificationFailed() {
        this.status = CardBlockStatus.VERIFICATION_FAILED;
    }

    public void markBlocked(String maskedCardReference) {
        this.maskedCardReference = maskedCardReference;
        this.status = CardBlockStatus.BLOCKED;
    }

    public void markEscalated() {
        this.status = CardBlockStatus.ESCALATED;
    }

    /** Reverses a block -- only meaningful from {@link CardBlockStatus#BLOCKED}, enforced by the
     * caller ({@code CardBlockWorkflowService.unblockCard}), not here: this class doesn't own the
     * "who's allowed to reverse a block" policy, the same division of responsibility {@link
     * #markBlocked} already keeps by not itself deciding when it's called. */
    public void markUnblocked() {
        this.status = CardBlockStatus.UNBLOCKED;
    }
}
