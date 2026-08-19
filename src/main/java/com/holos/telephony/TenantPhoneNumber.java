package com.holos.telephony;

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
 * A phone number provisioned for a tenant through a real provider — the durable record of the
 * fact, not the provisioning workflow itself (see {@code NumberProvisioningService} for that). One
 * row per number, not one row per tenant: a tenant can reasonably hold both a
 * {@link PhoneNumberSeries#TRANSACTIONAL_1600} number and a {@link PhoneNumberSeries#PROMOTIONAL_140}
 * number at once.
 */
@Entity
@Table(name = "tenant_phone_number")
public class TenantPhoneNumber {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "phone_number", nullable = false, unique = true, updatable = false, length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "series", nullable = false, updatable = false, length = 20)
    private PhoneNumberSeries series;

    @Column(name = "provider", nullable = false, updatable = false, length = 20)
    private String provider;

    @Column(name = "provider_reference", nullable = false, updatable = false, length = 120)
    private String providerReference;

    @Column(name = "friendly_name", length = 120)
    private String friendlyName;

    @Column(name = "provisioned_at", nullable = false, updatable = false)
    private Instant provisionedAt;

    /** Nullable: a number can go unbound, in which case inbound-call routing falls back to the
     * tenant's default prompt policy rather than a specific {@link com.holos.agent.AgentDefinition}. */
    @Column(name = "agent_definition_id")
    private Long agentDefinitionId;

    protected TenantPhoneNumber() {
    }

    public TenantPhoneNumber(
            String tenantId,
            String phoneNumber,
            PhoneNumberSeries series,
            String provider,
            String providerReference,
            String friendlyName
    ) {
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.phoneNumber = Objects.requireNonNull(phoneNumber, "phoneNumber");
        this.series = Objects.requireNonNull(series, "series");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.providerReference = Objects.requireNonNull(providerReference, "providerReference");
        this.friendlyName = friendlyName;
    }

    @PrePersist
    void prePersist() {
        this.provisionedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public PhoneNumberSeries getSeries() {
        return series;
    }

    public String getProvider() {
        return provider;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public String getFriendlyName() {
        return friendlyName;
    }

    public Instant getProvisionedAt() {
        return provisionedAt;
    }

    public Long getAgentDefinitionId() {
        return agentDefinitionId;
    }

    public void bindAgent(Long agentDefinitionId) {
        this.agentDefinitionId = agentDefinitionId;
    }
}
