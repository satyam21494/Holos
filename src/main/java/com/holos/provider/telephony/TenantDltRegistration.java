package com.holos.provider.telephony;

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

/**
 * Tracks one tenant's real-world India DLT registration -- the record of where they are in a
 * process this codebase cannot complete on their behalf (no DLT platform exposes a public API for
 * a third party like Holos to submit registrations against; every step here corresponds to
 * something the tenant does on their own chosen DLT platform's own dashboard, using their own
 * company's KYC documents). See {@link TenantDltRegistrationService}'s own javadoc for the full
 * step-by-step shape and {@link DltRegistrationStatus} for why it only ever moves forward.
 *
 * <p>One row per tenant: unlike {@link TenantTelephonyCredential} (which allows a tenant to hold
 * both a Twilio and an Exotel credential at once), a tenant only ever has one Principal Entity /
 * sender ID / template registration in flight -- DLT registration is an identity, not a
 * per-provider connection.
 */
@Entity
@Table(name = "tenant_dlt_registration")
public class TenantDltRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, unique = true, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DltRegistrationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "dlt_platform", nullable = false, updatable = false, length = 20)
    private DltPlatform dltPlatform;

    @Column(name = "company_name", nullable = false, updatable = false, length = 200)
    private String companyName;

    @Column(name = "gst_number", nullable = false, updatable = false, length = 20)
    private String gstNumber;

    @Column(name = "pan_number", nullable = false, updatable = false, length = 20)
    private String panNumber;

    @Column(name = "authorized_signatory_name", nullable = false, updatable = false, length = 200)
    private String authorizedSignatoryName;

    /** The Principal Entity id the tenant's chosen DLT platform issued them -- entered here only
     * once it genuinely exists, never fabricated or guessed. */
    @Column(name = "principal_entity_id", length = 120)
    private String principalEntityId;

    @Column(name = "desired_sender_id", length = 20)
    private String desiredSenderId;

    /** May differ from {@link #desiredSenderId} -- a DLT platform can approve a variant of what
     * was requested (case, availability), so this is recorded separately rather than assumed
     * identical. */
    @Column(name = "approved_sender_id", length = 20)
    private String approvedSenderId;

    @Column(name = "template_text", length = 2000)
    private String templateText;

    @Column(name = "dlt_template_id", length = 120)
    private String dltTemplateId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TenantDltRegistration() {
    }

    public TenantDltRegistration(
            String tenantId,
            DltPlatform dltPlatform,
            String companyName,
            String gstNumber,
            String panNumber,
            String authorizedSignatoryName
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.dltPlatform = Objects.requireNonNull(dltPlatform, "dltPlatform");
        this.companyName = Objects.requireNonNull(companyName, "companyName");
        this.gstNumber = Objects.requireNonNull(gstNumber, "gstNumber");
        this.panNumber = Objects.requireNonNull(panNumber, "panNumber");
        this.authorizedSignatoryName = Objects.requireNonNull(authorizedSignatoryName, "authorizedSignatoryName");
        this.status = DltRegistrationStatus.ENTITY_SUBMITTED;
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

    /** Enforces the forward-only rule described on {@link DltRegistrationStatus} -- callers never
     * set {@link #status} directly. */
    void advanceTo(DltRegistrationStatus target) {
        if (target.ordinal() <= this.status.ordinal()) {
            throw new DltRegistrationStateException(
                    "Cannot move DLT registration for tenant " + tenantId + " from " + status
                            + " to " + target + " -- registration only moves forward");
        }
        this.status = target;
    }

    public void requireStatus(DltRegistrationStatus expected) {
        if (this.status != expected) {
            throw new DltRegistrationStateException(
                    "Tenant " + tenantId + "'s DLT registration is " + status + ", not " + expected
                            + " -- complete the earlier steps first");
        }
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public DltRegistrationStatus getStatus() {
        return status;
    }

    public DltPlatform getDltPlatform() {
        return dltPlatform;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public String getPanNumber() {
        return panNumber;
    }

    public String getAuthorizedSignatoryName() {
        return authorizedSignatoryName;
    }

    public String getPrincipalEntityId() {
        return principalEntityId;
    }

    public void setPrincipalEntityId(String principalEntityId) {
        this.principalEntityId = Objects.requireNonNull(principalEntityId, "principalEntityId");
        advanceTo(DltRegistrationStatus.ENTITY_APPROVED);
    }

    public String getDesiredSenderId() {
        return desiredSenderId;
    }

    public void setDesiredSenderId(String desiredSenderId) {
        this.desiredSenderId = Objects.requireNonNull(desiredSenderId, "desiredSenderId");
        advanceTo(DltRegistrationStatus.SENDER_ID_SUBMITTED);
    }

    public String getApprovedSenderId() {
        return approvedSenderId;
    }

    public void setApprovedSenderId(String approvedSenderId) {
        this.approvedSenderId = Objects.requireNonNull(approvedSenderId, "approvedSenderId");
        advanceTo(DltRegistrationStatus.SENDER_ID_APPROVED);
    }

    public String getTemplateText() {
        return templateText;
    }

    public void setTemplateText(String templateText) {
        this.templateText = Objects.requireNonNull(templateText, "templateText");
        advanceTo(DltRegistrationStatus.TEMPLATE_SUBMITTED);
    }

    public String getDltTemplateId() {
        return dltTemplateId;
    }

    public void setDltTemplateId(String dltTemplateId) {
        this.dltTemplateId = Objects.requireNonNull(dltTemplateId, "dltTemplateId");
        advanceTo(DltRegistrationStatus.TEMPLATE_APPROVED);
    }

    public void markActive() {
        advanceTo(DltRegistrationStatus.ACTIVE);
    }

    void importApproved(String principalEntityId, String senderId, String templateId, String templateText) {
        if (status != DltRegistrationStatus.ENTITY_SUBMITTED) {
            throw new DltRegistrationStateException("Only a newly created registration can import approvals");
        }
        this.principalEntityId = Objects.requireNonNull(principalEntityId, "principalEntityId");
        this.desiredSenderId = Objects.requireNonNull(senderId, "senderId");
        this.approvedSenderId = senderId;
        this.dltTemplateId = Objects.requireNonNull(templateId, "templateId");
        this.templateText = Objects.requireNonNull(templateText, "templateText");
        this.status = DltRegistrationStatus.TEMPLATE_APPROVED;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
