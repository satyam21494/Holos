package com.holos.monitoring;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "supervisor_action")
public class SupervisorAction {
    @Id @Column(length = 80) private String actionId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 120) private String sessionId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private SupervisorActionType actionType;
    @Column(nullable = false, length = 120) private String operatorUser;
    @Column(length = 120) private String targetUser;
    @Column(length = 2000) private String message;
    @Column(nullable = false, length = 80) private String provider;
    @Column(nullable = false, length = 30) private String status;
    @Column(nullable = false) private Instant createdAt;
    protected SupervisorAction() { }
    public SupervisorAction(String tenantId, String sessionId, SupervisorActionType actionType, String operatorUser,
                            String targetUser, String message, String provider, String status) {
        this.actionId = "sup_" + UUID.randomUUID(); this.tenantId = tenantId; this.sessionId = sessionId;
        this.actionType = actionType; this.operatorUser = operatorUser; this.targetUser = targetUser;
        this.message = message; this.provider = provider; this.status = status; this.createdAt = Instant.now();
    }
    public String getActionId() { return actionId; } public String getTenantId() { return tenantId; }
    public String getSessionId() { return sessionId; } public SupervisorActionType getActionType() { return actionType; }
    public String getOperatorUser() { return operatorUser; } public String getTargetUser() { return targetUser; }
    public String getMessage() { return message; } public String getProvider() { return provider; }
    public String getStatus() { return status; } public Instant getCreatedAt() { return createdAt; }
}
