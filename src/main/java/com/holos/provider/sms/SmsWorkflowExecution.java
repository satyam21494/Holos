package com.holos.provider.sms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_workflow_execution")
public class SmsWorkflowExecution {
    @Id @Column(length = 80) private String executionId;
    @Column(nullable = false, length = 80) private String workflowId;
    @Column(nullable = false, length = 80) private String tenantId;
    @Column(nullable = false, length = 40) private String toPhoneNumber;
    @Column(nullable = false, columnDefinition = "TEXT") private String variablesJson;
    @Column(length = 80) private String deliveryId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private SmsWorkflowExecutionStatus status;
    @Column(nullable = false) private Instant createdAt;
    protected SmsWorkflowExecution() { }
    public SmsWorkflowExecution(String workflowId, String tenantId, String toPhoneNumber, String variablesJson) {
        this.executionId = "smsexec_" + UUID.randomUUID(); this.workflowId = workflowId; this.tenantId = tenantId; this.toPhoneNumber = toPhoneNumber; this.variablesJson = variablesJson; this.status = SmsWorkflowExecutionStatus.QUEUED; this.createdAt = Instant.now();
    }
    public void result(SmsDelivery delivery) { deliveryId = delivery.getDeliveryId(); status = delivery.getStatus() == SmsDeliveryStatus.BLOCKED || delivery.getStatus() == SmsDeliveryStatus.FAILED ? SmsWorkflowExecutionStatus.FAILED : SmsWorkflowExecutionStatus.SENT; }
    public String getExecutionId() { return executionId; } public String getWorkflowId() { return workflowId; }
    public String getTenantId() { return tenantId; } public String getToPhoneNumber() { return toPhoneNumber; }
    public String getVariablesJson() { return variablesJson; } public String getDeliveryId() { return deliveryId; }
    public SmsWorkflowExecutionStatus getStatus() { return status; } public Instant getCreatedAt() { return createdAt; }
}
