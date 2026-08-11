package com.bankvoiceagent.industry.workflow;

import com.bankvoiceagent.industry.IndustryType;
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
import java.time.Instant;

@Entity
@Table(name = "industry_workflow_requests")
public class IndustryWorkflowRequestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true, length = 80)
    private String requestId;

    @Column(name = "tenant_id", nullable = false, length = 80)
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private IndustryType industry;

    @Column(name = "workflow_key", nullable = false, length = 80)
    private String workflowKey;

    @Column(name = "customer_reference", nullable = false, length = 120)
    private String customerReference;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(length = 160)
    private String externalReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private IndustryWorkflowRequestStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected IndustryWorkflowRequestRecord() {
    }

    public IndustryWorkflowRequestRecord(
            String requestId,
            String tenantId,
            IndustryType industry,
            String workflowKey,
            String customerReference,
            String summary,
            String externalReference
    ) {
        this.requestId = requestId;
        this.tenantId = tenantId;
        this.industry = industry;
        this.workflowKey = workflowKey;
        this.customerReference = customerReference;
        this.summary = summary;
        this.externalReference = externalReference;
        this.status = IndustryWorkflowRequestStatus.OPEN;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = this.createdAt == null ? now : this.createdAt;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getRequestId() { return requestId; }
    public String getTenantId() { return tenantId; }
    public IndustryType getIndustry() { return industry; }
    public String getWorkflowKey() { return workflowKey; }
    public String getCustomerReference() { return customerReference; }
    public String getSummary() { return summary; }
    public String getExternalReference() { return externalReference; }
    public IndustryWorkflowRequestStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
