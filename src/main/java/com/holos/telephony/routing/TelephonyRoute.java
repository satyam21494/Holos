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

/** A tenant-owned carrier/trunk candidate used by the outbound route selector. */
@Entity
@Table(name = "telephony_route", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "route_id"}))
public class TelephonyRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "route_id", nullable = false, updatable = false, length = 80)
    private String routeId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TelephonyCredentialProvider provider;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "country_iso", nullable = false, length = 2)
    private String countryIso;

    @Column(length = 80)
    private String region;

    @Column(name = "carrier_name", nullable = false, length = 120)
    private String carrierName;

    @Column(name = "trunk_reference", length = 160)
    private String trunkReference;

    @Column(nullable = false)
    private int priority;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "max_latency_ms")
    private Integer maxLatencyMs;

    @Column(name = "max_jitter_ms")
    private Integer maxJitterMs;

    @Column(name = "min_mos")
    private Double minMos;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TelephonyRoute() {
    }

    public TelephonyRoute(
            String tenantId,
            TelephonyCredentialProvider provider,
            String name,
            String countryIso,
            String region,
            String carrierName,
            String trunkReference,
            int priority,
            Integer maxLatencyMs,
            Integer maxJitterMs,
            Double minMos
    ) {
        this.routeId = "route_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.name = Objects.requireNonNull(name, "name");
        this.countryIso = normalizeCountry(countryIso);
        this.region = blankToNull(region);
        this.carrierName = Objects.requireNonNull(carrierName, "carrierName");
        this.trunkReference = blankToNull(trunkReference);
        this.priority = priority;
        this.maxLatencyMs = maxLatencyMs;
        this.maxJitterMs = maxJitterMs;
        this.minMos = minMos;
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

    public void disable() {
        enabled = false;
    }

    public void enable() {
        enabled = true;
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
    public String getRouteId() { return routeId; }
    public String getTenantId() { return tenantId; }
    public TelephonyCredentialProvider getProvider() { return provider; }
    public String getName() { return name; }
    public String getCountryIso() { return countryIso; }
    public String getRegion() { return region; }
    public String getCarrierName() { return carrierName; }
    public String getTrunkReference() { return trunkReference; }
    public int getPriority() { return priority; }
    public boolean isEnabled() { return enabled; }
    public Integer getMaxLatencyMs() { return maxLatencyMs; }
    public Integer getMaxJitterMs() { return maxJitterMs; }
    public Double getMinMos() { return minMos; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
