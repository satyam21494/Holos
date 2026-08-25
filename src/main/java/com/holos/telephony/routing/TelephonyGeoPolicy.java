package com.holos.telephony.routing;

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

/** Allow/block rule. Use countryIso '*' as a tenant-wide default rule. */
@Entity
@Table(name = "telephony_geo_policy", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "direction", "country_iso", "region"}))
public class TelephonyGeoPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_id", nullable = false, unique = true, updatable = false, length = 80)
    private String policyId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TelephonyRouteDirection direction;

    @Column(name = "country_iso", nullable = false, length = 2)
    private String countryIso;

    @Column(length = 80)
    private String region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TelephonyRouteAction action;

    @Column(name = "suspicious_score_threshold", nullable = false)
    private int suspiciousScoreThreshold;

    @Column(name = "max_calls_per_hour")
    private Integer maxCallsPerHour;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TelephonyGeoPolicy() {
    }

    public TelephonyGeoPolicy(
            String tenantId,
            TelephonyRouteDirection direction,
            String countryIso,
            String region,
            TelephonyRouteAction action,
            int suspiciousScoreThreshold,
            Integer maxCallsPerHour
    ) {
        this.policyId = "geo_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.direction = Objects.requireNonNull(direction, "direction");
        this.countryIso = normalizeCountryOrWildcard(countryIso);
        this.region = blankToNull(region);
        this.action = Objects.requireNonNull(action, "action");
        this.suspiciousScoreThreshold = suspiciousScoreThreshold;
        this.maxCallsPerHour = maxCallsPerHour;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() { updatedAt = Instant.now(); }

    public void disable() { enabled = false; }
    public void enable() { enabled = true; }

    private static String normalizeCountryOrWildcard(String value) {
        String normalized = Objects.requireNonNull(value, "countryIso").trim().toUpperCase(Locale.ROOT);
        if (!"*".equals(normalized) && !normalized.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("countryIso must be '*' or an ISO-3166 alpha-2 code");
        }
        return normalized;
    }

    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public Long getId() { return id; }
    public String getPolicyId() { return policyId; }
    public String getTenantId() { return tenantId; }
    public TelephonyRouteDirection getDirection() { return direction; }
    public String getCountryIso() { return countryIso; }
    public String getRegion() { return region; }
    public TelephonyRouteAction getAction() { return action; }
    public int getSuspiciousScoreThreshold() { return suspiciousScoreThreshold; }
    public Integer getMaxCallsPerHour() { return maxCallsPerHour; }
    public boolean isEnabled() { return enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
