package com.holos.telephony.routing;

import com.holos.provider.telephony.TelephonyCredentialProvider;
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
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Provider registration metadata for caller identity, STIR/SHAKEN, and CNAM. */
@Entity
@Table(name = "telephony_caller_identity", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "phone_number"}))
public class TelephonyCallerIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "identity_id", nullable = false, unique = true, updatable = false, length = 80)
    private String identityId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TelephonyCredentialProvider provider;

    @Column(name = "phone_number", nullable = false, length = 32)
    private String phoneNumber;

    @Column(name = "country_iso", nullable = false, length = 2)
    private String countryIso;

    @Column(name = "display_name", length = 80)
    private String displayName;

    @Column(name = "brand_name", length = 120)
    private String brandName;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_status", nullable = false, length = 20)
    private CallerIdentityRegistrationStatus registrationStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "stir_status", nullable = false, length = 20)
    private StirShakenStatus stirStatus;

    @Column(length = 1)
    private String attestation;

    @Enumerated(EnumType.STRING)
    @Column(name = "cnam_status", nullable = false, length = 20)
    private CnamStatus cnamStatus;

    @Column(name = "provider_reference", length = 160)
    private String providerReference;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TelephonyCallerIdentity() {
    }

    public TelephonyCallerIdentity(
            String tenantId,
            TelephonyCredentialProvider provider,
            String phoneNumber,
            String countryIso,
            String displayName,
            String brandName
    ) {
        this.identityId = "cid_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "phoneNumber");
        this.countryIso = normalizeCountry(countryIso);
        this.displayName = blankToNull(displayName);
        this.brandName = blankToNull(brandName);
        this.registrationStatus = CallerIdentityRegistrationStatus.PENDING;
        this.stirStatus = StirShakenStatus.PENDING;
        this.cnamStatus = this.displayName == null && this.brandName == null
                ? CnamStatus.NOT_CONFIGURED : CnamStatus.PENDING;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public void applyProviderStatus(
            CallerIdentityRegistrationStatus registrationStatus,
            StirShakenStatus stirStatus,
            String attestation,
            CnamStatus cnamStatus,
            String providerReference
    ) {
        this.registrationStatus = Objects.requireNonNull(registrationStatus, "registrationStatus");
        this.stirStatus = Objects.requireNonNull(stirStatus, "stirStatus");
        this.attestation = attestation == null || attestation.isBlank() ? null : attestation.trim().toUpperCase(Locale.ROOT);
        if (this.attestation != null && !this.attestation.matches("[ABC]")) {
            throw new IllegalArgumentException("attestation must be A, B, or C");
        }
        this.cnamStatus = Objects.requireNonNull(cnamStatus, "cnamStatus");
        this.providerReference = blankToNull(providerReference);
    }

    public void disable() { enabled = false; registrationStatus = CallerIdentityRegistrationStatus.DISABLED; }
    public void enable() { enabled = true; }

    /**
     * Holos only permits a caller identity to enter the routing decision after provider verification.
     * For US destinations, Plivo's A-level STIR/SHAKEN result is also required; Holos does not forge
     * a carrier signature or claim a provider-side registration is complete.
     */
    public boolean trustedFor(String destinationCountryIso) {
        if (!enabled || registrationStatus != CallerIdentityRegistrationStatus.VERIFIED) return false;
        if (cnamStatus == CnamStatus.REJECTED) return false;
        return !"US".equalsIgnoreCase(destinationCountryIso) || stirStatus == StirShakenStatus.VERIFIED;
    }

    private static String normalizeCountry(String value) {
        String normalized = Objects.requireNonNull(value, "countryIso").trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("countryIso must be an ISO-3166 alpha-2 code");
        }
        return normalized;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public Long getId() { return id; }
    public String getIdentityId() { return identityId; }
    public String getTenantId() { return tenantId; }
    public TelephonyCredentialProvider getProvider() { return provider; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getCountryIso() { return countryIso; }
    public String getDisplayName() { return displayName; }
    public String getBrandName() { return brandName; }
    public CallerIdentityRegistrationStatus getRegistrationStatus() { return registrationStatus; }
    public StirShakenStatus getStirStatus() { return stirStatus; }
    public String getAttestation() { return attestation; }
    public CnamStatus getCnamStatus() { return cnamStatus; }
    public String getProviderReference() { return providerReference; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
