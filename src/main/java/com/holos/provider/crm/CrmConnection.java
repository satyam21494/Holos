package com.holos.provider.crm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/**
 * One CRM connection per tenant — which CRM a tenant uses is their own choice, not something this
 * codebase infers from {@code TenantMarketProfile} the way SMS/WhatsApp carrier selection is.
 *
 * <p>{@link #secondaryCredential} and {@link #apiDomain} carry different real meanings per
 * {@link #provider} — see the migration that created this table for the full mapping. Most
 * notably: a {@link CrmProvider#SALESFORCE} connection requires {@link #secondaryCredential} to
 * name a real, org-admin-provisioned External ID field API name (e.g. {@code Phone_Number__c}) —
 * Salesforce's upsert-by-external-id endpoint has no built-in phone-number match, unlike Zoho's
 * {@code duplicate_check_fields} or LeadSquared's default email/phone matching.
 */
@Entity
@Table(name = "crm_connection")
public class CrmConnection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, unique = true, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CrmProvider provider;

    @Column(name = "access_token", nullable = false, length = 2000)
    private String accessToken;

    @Column(name = "secondary_credential", length = 500)
    private String secondaryCredential;

    @Column(name = "api_domain", length = 500)
    private String apiDomain;

    /** Provider-specific, optional config beyond the three fields above — currently only
     * LeadSquared uses it: the numeric {@code ActivityEvent} code (from LeadSquared's own
     * {@code ActivityTypes.Get} API or Settings > Customization > Custom Activities & Scores) that
     * {@link LeadSquaredCrmClient} posts call/message summaries under. Genuinely per-account, not a
     * constant Holos can hardcode — see the migration that added this column. Null means
     * {@link LeadSquaredCrmClient} upserts the lead but skips activity logging, matching this
     * class's existing behavior before this field existed. */
    @Column(name = "activity_config", length = 200)
    private String activityConfig;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CrmConnection() {
    }

    public CrmConnection(
            String tenantId,
            CrmProvider provider,
            String accessToken,
            String secondaryCredential,
            String apiDomain
    ) {
        this(tenantId, provider, accessToken, secondaryCredential, apiDomain, null);
    }

    public CrmConnection(
            String tenantId,
            CrmProvider provider,
            String accessToken,
            String secondaryCredential,
            String apiDomain,
            String activityConfig
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.accessToken = Objects.requireNonNull(accessToken, "accessToken");
        this.secondaryCredential = secondaryCredential;
        this.apiDomain = apiDomain;
        this.activityConfig = activityConfig;
        this.enabled = true;
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public void disable() {
        this.enabled = false;
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public CrmProvider getProvider() {
        return provider;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getSecondaryCredential() {
        return secondaryCredential;
    }

    public String getApiDomain() {
        return apiDomain;
    }

    public String getActivityConfig() {
        return activityConfig;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
