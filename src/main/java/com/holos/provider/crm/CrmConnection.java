package com.holos.provider.crm;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import com.holos.provider.telephony.EncryptedCredentialConverter;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * One CRM connection per tenant — which CRM a tenant uses is their own choice, not something this
 * codebase infers from {@code TenantMarketProfile} the way SMS/WhatsApp carrier selection is.
 *
 * <p>{@link #secondaryCredential} and {@link #apiDomain} carry different real meanings per
 * {@link #provider} — see the migration that created this table for the full mapping.
 * {@link #secondaryCredential} is LeadSquared's secretKey; unused for Zoho/HubSpot/Salesforce, all
 * three of which resolve an existing record by searching/querying a standard phone field (Zoho's
 * {@code Leads/search}, HubSpot's CRM Search API, Salesforce's ordinary SOQL {@code query}) rather
 * than an upsert-by-special-field call that would need the tenant's own CRM admin to pre-configure
 * something beyond an access token — see each client's own javadoc for why that upsert-shaped
 * alternative was deliberately not used.
 *
 * <p>{@link #accessToken}/{@link #secondaryCredential} are encrypted at rest via
 * {@link EncryptedCredentialConverter} — the same fail-closed AES-256-GCM converter
 * {@code TenantTelephonyCredential} already used, reused here rather than duplicated. Previously
 * plaintext: the migration that created this table (V26) never applied one, an open gap this
 * codebase's own {@code V49__ready_made_crm_calendar_and_data_source_integrations.sql} comment
 * explicitly named ("production deployments should encrypt these columns ... before enabling live
 * mode") for the sibling {@code calendar_connection}/{@code data_source_connection} tables this
 * same fix also closes.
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

    // 4000, not 2000 (V54 widened the real column) -- base64-encoded AES-256-GCM ciphertext plus
    // the "enc:v1:" prefix and IV/tag overhead can exceed 2000 characters for a legitimately long
    // real OAuth token, a risk the plaintext column never had.
    @Column(name = "access_token", nullable = false, length = 4000)
    @Convert(converter = EncryptedCredentialConverter.class)
    private String accessToken;

    @Column(name = "secondary_credential", length = 500)
    @Convert(converter = EncryptedCredentialConverter.class)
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

    @Column(name = "rotated_at")
    private Instant rotatedAt;

    @Column(name = "rotated_by", length = 120)
    private String rotatedBy;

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
        // Only defaults when unset -- preserveOriginalCreatedAt (below) may already have set this
        // before save() triggers the insert, and must survive it.
        if (this.createdAt == null) {
            this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
    }

    public void disable() {
        this.enabled = false;
    }

    /** C4: a real rotation audit trail. Called by {@code CrmConnectionService} on this new row
     * after a prior connection for the same tenant existed and was replaced. */
    void markRotated(Instant when, String actor) {
        this.rotatedAt = Objects.requireNonNull(when, "when").truncatedTo(ChronoUnit.MICROS);
        this.rotatedBy = actor;
    }

    /** Carries the original row's {@code createdAt} onto its replacement, so "first connected"
     * survives a rotation instead of resetting -- see {@link #prePersist}. */
    void preserveOriginalCreatedAt(Instant originalCreatedAt) {
        this.createdAt = Objects.requireNonNull(originalCreatedAt, "originalCreatedAt");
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

    public Instant getRotatedAt() {
        return rotatedAt;
    }

    public String getRotatedBy() {
        return rotatedBy;
    }
}
