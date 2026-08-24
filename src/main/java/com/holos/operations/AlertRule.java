package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "operator_alert_rule")
public class AlertRule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "rule_id", nullable = false, unique = true) private String ruleId;
    @Column(nullable = false) private String tenantId;
    @Column(nullable = false) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private AlertMetric metric;
    @Column(nullable = false) private double threshold;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private AlertSeverity severity;
    @Column(nullable = false) private boolean enabled;
    @Column(nullable = false, columnDefinition = "TEXT") private String notificationChannelsJson;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    protected AlertRule() {}
    public AlertRule(String tenantId, String name, AlertMetric metric, double threshold, AlertSeverity severity, String channels) {
        this.ruleId = "alr_" + UUID.randomUUID(); this.tenantId = tenantId; this.name = name; this.metric = metric;
        this.threshold = threshold; this.severity = severity; this.enabled = true; this.notificationChannelsJson = channels;
        this.createdAt = Instant.now(); this.updatedAt = this.createdAt;
    }
    public void update(String name, AlertMetric metric, double threshold, AlertSeverity severity, boolean enabled, String channels) {
        this.name = name; this.metric = metric; this.threshold = threshold; this.severity = severity; this.enabled = enabled;
        this.notificationChannelsJson = channels; this.updatedAt = Instant.now();
    }
    public String getRuleId() { return ruleId; } public String getTenantId() { return tenantId; } public String getName() { return name; }
    public AlertMetric getMetric() { return metric; } public double getThreshold() { return threshold; } public AlertSeverity getSeverity() { return severity; }
    public boolean isEnabled() { return enabled; } public String getNotificationChannelsJson() { return notificationChannelsJson; }
    public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
