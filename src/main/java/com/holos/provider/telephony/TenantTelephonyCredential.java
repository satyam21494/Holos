package com.holos.provider.telephony;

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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * A tenant's own Twilio or Exotel account, so their calls/SMS run against their own vendor
 * account and billing instead of the platform's shared one -- the gap named in
 * {@code docs/holos-rebuild-plan.md} #13: "every tenant currently rides on your own Twilio/
 * Exotel/OpenAI keys." One row per (tenant, provider): a tenant may configure Twilio, Exotel, or
 * both at once (unlike {@code CrmConnection}, which is one-per-tenant regardless of vendor,
 * because CRM choice is exclusive but a tenant can reasonably run Indian SMS through their own
 * Exotel account and Global voice through their own Twilio account simultaneously).
 *
 * <p>Field meaning depends on {@link #provider}, the same "generic columns, vendor-specific
 * meaning" shape {@code CrmConnection} already established in this codebase: for
 * {@link TelephonyCredentialProvider#TWILIO}, {@code accountSid}/{@code authToken}/
 * {@code fromNumber} are used and everything else stays null; for
 * {@link TelephonyCredentialProvider#EXOTEL}, {@code accountSid}/{@code apiKey}/{@code authToken}
 * (holding Exotel's API token)/{@code subdomain} are used, plus the SMS-specific
 * {@code smsSenderId}/{@code smsDltEntityId}/{@code smsDltTemplateId} -- India's DLT sender-id
 * registration is inherently per-brand, so this cannot be a platform-shared value the way a
 * Twilio account arguably could be; every tenant sending Indian SMS through their own Exotel
 * account needs their own registered sender id here regardless.
 *
 * <p>{@link #authToken} and {@link #apiKey} are the real secrets and are the only two fields
 * encrypted at rest ({@link EncryptedCredentialConverter}) -- {@code accountSid}/{@code
 * fromNumber}/{@code subdomain}/DLT fields are account identifiers or public routing metadata,
 * not secrets, the same distinction Twilio/Exotel's own dashboards draw.
 */
@Entity
@Table(name = "tenant_telephony_credential", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "provider"}))
public class TenantTelephonyCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private TelephonyCredentialProvider provider;

    @Column(name = "account_sid", nullable = false, length = 120)
    private String accountSid;

    @Convert(converter = EncryptedCredentialConverter.class)
    @Column(name = "auth_token", nullable = false, length = 2000)
    private String authToken;

    @Convert(converter = EncryptedCredentialConverter.class)
    @Column(name = "api_key", length = 2000)
    private String apiKey;

    @Column(name = "from_number", length = 20)
    private String fromNumber;

    @Column(length = 255)
    private String subdomain;

    @Column(name = "sms_sender_id", length = 20)
    private String smsSenderId;

    @Column(name = "sms_dlt_entity_id", length = 120)
    private String smsDltEntityId;

    @Column(name = "sms_dlt_template_id", length = 120)
    private String smsDltTemplateId;

    @Column(nullable = false)
    private boolean enabled;

    /** {@link TelephonyCredentialSource#PLATFORM_SHARED_DEFAULT} never appears here -- that value
     * exists only on {@link ResolvedTwilioCredentials}, for the "no row at all" resolver fallback.
     * A persisted row is always either {@code TENANT_PROVIDED} (the tenant typed these in) or
     * {@code PLATFORM_MANAGED_SUBACCOUNT} (created via {@link TwilioSubaccountClient}), and that
     * distinction is what decides whether usage against it gets metered back to the tenant -- see
     * {@code TwilioSmsClient.send}. */
    @Enumerated(EnumType.STRING)
    @Column(name = "credential_source", nullable = false, updatable = false, length = 30)
    private TelephonyCredentialSource credentialSource;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** C4 (docs/production-launch-roadmap.md): a real rotation audit trail, not just "encrypted
     * storage exists, no rotation process." {@code rotatedAt}/{@code rotatedBy} are null until the
     * first real rotation -- {@link TenantTelephonyCredentialService}'s own "replace" pattern
     * (delete the old row, insert a fresh one) meant every reconnect looked identical to a first
     * connect before this, with {@code createdAt} itself resetting on every rotation and nothing
     * anywhere recording who last touched a live third-party secret or when. See
     * {@link #markRotated} for how a rotation actually gets stamped, and
     * {@link #preserveOriginalCreatedAt} for why {@code createdAt} survives a rotation now instead
     * of resetting. */
    @Column(name = "rotated_at")
    private Instant rotatedAt;

    @Column(name = "rotated_by", length = 120)
    private String rotatedBy;

    protected TenantTelephonyCredential() {
    }

    public TenantTelephonyCredential(
            String tenantId,
            TelephonyCredentialProvider provider,
            String accountSid,
            String authToken,
            String apiKey,
            String fromNumber,
            String subdomain,
            String smsSenderId,
            String smsDltEntityId,
            String smsDltTemplateId,
            TelephonyCredentialSource credentialSource
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.accountSid = Objects.requireNonNull(accountSid, "accountSid");
        this.authToken = Objects.requireNonNull(authToken, "authToken");
        this.apiKey = apiKey;
        this.fromNumber = fromNumber;
        this.subdomain = subdomain;
        this.smsSenderId = smsSenderId;
        this.smsDltEntityId = smsDltEntityId;
        this.smsDltTemplateId = smsDltTemplateId;
        this.credentialSource = Objects.requireNonNull(credentialSource, "credentialSource");
        if (credentialSource == TelephonyCredentialSource.PLATFORM_SHARED_DEFAULT) {
            throw new IllegalArgumentException(
                    "PLATFORM_SHARED_DEFAULT is a resolver-only fallback and can never be persisted");
        }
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

    /** Called by the service layer on this new row after a prior credential for the same
     * (tenant, provider) existed and was replaced -- {@code actor} is either a real resolved
     * {@code AuthenticatedActor} for the tenant-facing {@code connect} path, or a fixed
     * {@code "platform"} string for the platform-managed subaccount-provisioning paths, which
     * aren't a human rotating a typed-in secret but are still real, worth recording rotation
     * events. */
    void markRotated(Instant when, String actor) {
        this.rotatedAt = Objects.requireNonNull(when, "when").truncatedTo(ChronoUnit.MICROS);
        this.rotatedBy = actor;
    }

    /** Called by the service layer to carry the original row's {@code createdAt} onto its
     * replacement -- without this, {@code createdAt} silently resets to "now" on every rotation
     * (this class's constructor always fires {@link #prePersist} fresh), making "when was this
     * first connected" indistinguishable from "when was this last rotated." */
    void preserveOriginalCreatedAt(Instant originalCreatedAt) {
        this.createdAt = Objects.requireNonNull(originalCreatedAt, "originalCreatedAt");
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public TelephonyCredentialProvider getProvider() {
        return provider;
    }

    public String getAccountSid() {
        return accountSid;
    }

    public String getAuthToken() {
        return authToken;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getFromNumber() {
        return fromNumber;
    }

    public String getSubdomain() {
        return subdomain;
    }

    public String getSmsSenderId() {
        return smsSenderId;
    }

    public String getSmsDltEntityId() {
        return smsDltEntityId;
    }

    public String getSmsDltTemplateId() {
        return smsDltTemplateId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public TelephonyCredentialSource getCredentialSource() {
        return credentialSource;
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
