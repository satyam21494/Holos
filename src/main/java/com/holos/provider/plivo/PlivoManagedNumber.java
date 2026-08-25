package com.holos.provider.plivo;

import jakarta.persistence.Column;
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
import java.util.Objects;

@Entity
@Table(name = "plivo_managed_number", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "phone_number"}))
public class PlivoManagedNumber {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;
    @Column(name = "phone_number", nullable = false, updatable = false, length = 32)
    private String phoneNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private PlivoNumberType type;
    @Column(name = "country_iso", nullable = false, length = 2)
    private String countryIso;
    @Column(length = 120)
    private String alias;
    @Column(name = "provider_reference", length = 160)
    private String providerReference;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 24)
    private PlivoManagedNumberStatus status;
    @Column(name = "provisioned_at", nullable = false)
    private Instant provisionedAt;
    @Column(name = "released_at")
    private Instant releasedAt;

    protected PlivoManagedNumber() { }

    public PlivoManagedNumber(String tenantId, String phoneNumber, PlivoNumberType type, String countryIso,
                              String alias, String providerReference) {
        this.tenantId = Objects.requireNonNull(tenantId);
        this.phoneNumber = Objects.requireNonNull(phoneNumber);
        this.type = Objects.requireNonNull(type);
        this.countryIso = Objects.requireNonNull(countryIso).toUpperCase();
        this.alias = alias;
        this.providerReference = providerReference;
        this.status = PlivoManagedNumberStatus.ACTIVE;
    }

    @PrePersist void prePersist() { provisionedAt = Instant.now(); }
    public void release() { status = PlivoManagedNumberStatus.RELEASED; releasedAt = Instant.now(); }
    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getPhoneNumber() { return phoneNumber; }
    public PlivoNumberType getType() { return type; }
    public String getCountryIso() { return countryIso; }
    public String getAlias() { return alias; }
    public String getProviderReference() { return providerReference; }
    public PlivoManagedNumberStatus getStatus() { return status; }
    public Instant getProvisionedAt() { return provisionedAt; }
    public Instant getReleasedAt() { return releasedAt; }
}
