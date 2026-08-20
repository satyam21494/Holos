package com.holos.tenant;

import com.holos.industry.IndustryType;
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
@Table(name = "tenants")
public class TenantRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 160)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private IndustryType industry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TenantStatus status;

    @Column(nullable = false, length = 80)
    private String timezone;

    @Column(nullable = false, length = 20)
    private String defaultLanguage;

    @Column(length = 254)
    private String ownerEmail;

    /** What signup's optional segmentation question answered — see {@link TenantPersona}'s own
     * javadoc for why this is advisory, never a gate. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TenantPersona persona;

    @Enumerated(EnumType.STRING)
    @Column(name = "expected_monthly_call_minutes", length = 40)
    private ExpectedCallVolume expectedMonthlyCallVolume;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected TenantRecord() {
    }

    public TenantRecord(
            String tenantId,
            String displayName,
            IndustryType industry,
            String timezone,
            String defaultLanguage,
            String ownerEmail
    ) {
        this(tenantId, displayName, industry, timezone, defaultLanguage, ownerEmail, null, null);
    }

    public TenantRecord(
            String tenantId,
            String displayName,
            IndustryType industry,
            String timezone,
            String defaultLanguage,
            String ownerEmail,
            TenantPersona persona,
            ExpectedCallVolume expectedMonthlyCallVolume
    ) {
        this.tenantId = tenantId;
        this.displayName = displayName;
        this.industry = industry;
        this.status = TenantStatus.ACTIVE;
        this.timezone = timezone;
        this.defaultLanguage = defaultLanguage;
        this.ownerEmail = ownerEmail;
        this.persona = persona;
        this.expectedMonthlyCallVolume = expectedMonthlyCallVolume;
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

    public String getTenantId() { return tenantId; }
    public String getDisplayName() { return displayName; }
    public IndustryType getIndustry() { return industry; }
    public TenantStatus getStatus() { return status; }
    public String getTimezone() { return timezone; }
    public String getDefaultLanguage() { return defaultLanguage; }
    public String getOwnerEmail() { return ownerEmail; }
    public TenantPersona getPersona() { return persona; }
    public ExpectedCallVolume getExpectedMonthlyCallVolume() { return expectedMonthlyCallVolume; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
