package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "operator_alert_event")
public class AlertEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "event_id", nullable = false, unique = true) private String eventId;
    @Column(nullable = false) private String tenantId; @Column(nullable = false) private String ruleId;
    @Column(nullable = false) private String incidentKey; @Enumerated(EnumType.STRING) @Column(nullable = false) private AlertMetric metric;
    @Column(nullable = false) private double observedValue; @Column(nullable = false) private double threshold;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private AlertSeverity severity;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private AlertStatus status;
    @Column(nullable = false) private String summary; @Column(nullable = false) private Instant firstSeenAt; @Column(nullable = false) private Instant lastSeenAt;
    private Instant acknowledgedAt; private String acknowledgedBy; private Instant resolvedAt; private String resolvedBy;
    private Instant assignedAt; private String assignedTo;
    protected AlertEvent() {}
    public AlertEvent(String tenantId, AlertRule rule, double value, String summary) {
        this.eventId = "ale_" + UUID.randomUUID(); this.tenantId = tenantId; this.ruleId = rule.getRuleId(); this.incidentKey = rule.getRuleId() + ":" + rule.getMetric();
        this.metric = rule.getMetric(); this.observedValue = value; this.threshold = rule.getThreshold(); this.severity = rule.getSeverity(); this.status = AlertStatus.OPEN;
        this.summary = summary; this.firstSeenAt = Instant.now(); this.lastSeenAt = this.firstSeenAt;
    }
    public void touch(double value) { this.observedValue = value; this.lastSeenAt = Instant.now(); if (status == AlertStatus.RESOLVED) status = AlertStatus.OPEN; }
    public void acknowledge(String actor) { status = AlertStatus.ACKNOWLEDGED; acknowledgedBy = actor; acknowledgedAt = Instant.now(); }
    public void resolve(String actor) { status = AlertStatus.RESOLVED; resolvedBy = actor; resolvedAt = Instant.now(); }
    public void assign(String actor) { assignedTo = actor; assignedAt = Instant.now(); }
    public String getEventId() { return eventId; } public String getTenantId() { return tenantId; } public String getRuleId() { return ruleId; } public String getIncidentKey() { return incidentKey; }
    public AlertMetric getMetric() { return metric; } public double getObservedValue() { return observedValue; } public double getThreshold() { return threshold; } public AlertSeverity getSeverity() { return severity; } public AlertStatus getStatus() { return status; } public String getSummary() { return summary; } public Instant getFirstSeenAt() { return firstSeenAt; } public Instant getLastSeenAt() { return lastSeenAt; } public Instant getAcknowledgedAt() { return acknowledgedAt; } public String getAcknowledgedBy() { return acknowledgedBy; } public Instant getResolvedAt() { return resolvedAt; } public String getResolvedBy() { return resolvedBy; } public Instant getAssignedAt() { return assignedAt; } public String getAssignedTo() { return assignedTo; }
}
