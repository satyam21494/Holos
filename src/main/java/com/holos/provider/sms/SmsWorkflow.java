package com.holos.provider.sms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_workflow")
public class SmsWorkflow {
    @Id @Column(length = 80) private String workflowId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 160) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private SmsWorkflowType workflowType;
    @Column(nullable = false, length = 2000) private String template;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private SmsWorkflowStatus status;
    @Column(nullable = false) private boolean consentRequired;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    protected SmsWorkflow() { }
    public SmsWorkflow(String tenantId, String name, SmsWorkflowType workflowType, String template, boolean consentRequired) {
        this.workflowId = "smswf_" + UUID.randomUUID(); this.tenantId = tenantId; this.name = name; this.workflowType = workflowType;
        this.template = template; this.consentRequired = consentRequired; this.status = SmsWorkflowStatus.DRAFT; this.createdAt = Instant.now(); this.updatedAt = createdAt;
    }
    public void activate() { status = SmsWorkflowStatus.ACTIVE; }
    public void pause() { status = SmsWorkflowStatus.PAUSED; }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
    public String getWorkflowId() { return workflowId; } public String getTenantId() { return tenantId; }
    public String getName() { return name; } public SmsWorkflowType getWorkflowType() { return workflowType; }
    public String getTemplate() { return template; } public SmsWorkflowStatus getStatus() { return status; }
    public boolean isConsentRequired() { return consentRequired; } public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
