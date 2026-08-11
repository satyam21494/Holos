package com.bankvoiceagent.industry.consumer;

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
@Table(name = "consumer_service_requests")
public class ConsumerServiceRequestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true, length = 80)
    private String requestId;

    @Column(name = "tenant_id", nullable = false, length = 80)
    private String tenantId;

    @Column(name = "customer_reference", nullable = false, length = 120)
    private String customerReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ConsumerRequestType type;

    @Column(nullable = false, length = 1000)
    private String summary;

    @Column(length = 160)
    private String externalReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ConsumerRequestStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ConsumerServiceRequestRecord() {
    }

    public ConsumerServiceRequestRecord(
            String requestId,
            String tenantId,
            String customerReference,
            ConsumerRequestType type,
            String summary,
            String externalReference
    ) {
        this.requestId = requestId;
        this.tenantId = tenantId;
        this.customerReference = customerReference;
        this.type = type;
        this.summary = summary;
        this.externalReference = externalReference;
        this.status = ConsumerRequestStatus.OPEN;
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
    public String getCustomerReference() { return customerReference; }
    public ConsumerRequestType getType() { return type; }
    public String getSummary() { return summary; }
    public String getExternalReference() { return externalReference; }
    public ConsumerRequestStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
