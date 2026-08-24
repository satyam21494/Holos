package com.holos.operations;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "operator_alert_notification")
public class AlertNotification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String eventId; @Column(nullable = false) private String tenantId; @Column(nullable = false) private String channel; private String recipient; @Column(nullable = false) private String status; private Instant sentAt; private String errorMessage;
    protected AlertNotification() {}
    public AlertNotification(String eventId, String tenantId, String channel) { this.eventId = eventId; this.tenantId = tenantId; this.channel = channel; this.status = "QUEUED"; }
    public String getEventId() { return eventId; } public String getTenantId() { return tenantId; } public String getChannel() { return channel; } public String getRecipient() { return recipient; } public String getStatus() { return status; } public Instant getSentAt() { return sentAt; } public String getErrorMessage() { return errorMessage; }
}
