package com.holos.telephony.routing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "telephony_route_health")
public class TelephonyRouteHealthSample {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sample_id", nullable = false, unique = true, updatable = false, length = 80)
    private String sampleId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(name = "route_id", nullable = false, updatable = false, length = 80)
    private String routeId;

    @Column(name = "measured_at", nullable = false, updatable = false)
    private Instant measuredAt;

    @Column(name = "latency_ms", nullable = false)
    private int latencyMs;

    @Column(name = "jitter_ms", nullable = false)
    private int jitterMs;

    @Column(nullable = false)
    private double mos;

    @Column(name = "packet_loss_pct", nullable = false)
    private double packetLossPct;

    @Column(length = 80)
    private String source;

    protected TelephonyRouteHealthSample() {
    }

    public TelephonyRouteHealthSample(
            String tenantId,
            String routeId,
            int latencyMs,
            int jitterMs,
            double mos,
            double packetLossPct,
            String source,
            Instant measuredAt
    ) {
        this.sampleId = "health_" + UUID.randomUUID();
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.routeId = Objects.requireNonNull(routeId, "routeId");
        this.latencyMs = latencyMs;
        this.jitterMs = jitterMs;
        this.mos = mos;
        this.packetLossPct = packetLossPct;
        this.source = source == null || source.isBlank() ? null : source.trim();
        this.measuredAt = measuredAt == null ? Instant.now() : measuredAt;
    }

    @PrePersist
    void prePersist() {
        if (measuredAt == null) measuredAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getSampleId() { return sampleId; }
    public String getTenantId() { return tenantId; }
    public String getRouteId() { return routeId; }
    public Instant getMeasuredAt() { return measuredAt; }
    public int getLatencyMs() { return latencyMs; }
    public int getJitterMs() { return jitterMs; }
    public double getMos() { return mos; }
    public double getPacketLossPct() { return packetLossPct; }
    public String getSource() { return source; }
}
