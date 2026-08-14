package com.bankvoiceagent.billpay;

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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "bill_payment_cases")
public class BillPaymentCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 80)
    private String caseId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 120)
    private String customerId;

    @Column(length = 120)
    private String callSessionId;

    @Column(length = 80)
    private String authenticationSessionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BillerCategory category;

    @Column(length = 80)
    private String billerName;

    @Column(length = 60)
    private String consumerReference;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 3)
    private String currency;

    private LocalDate dueDate;

    @Column(length = 60)
    private String paymentReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BillPaymentStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected BillPaymentCase() {
    }

    public BillPaymentCase(
            String customerId,
            String callSessionId,
            String authenticationSessionId,
            BillerCategory category,
            String consumerReference
    ) {
        this.caseId = "bp_" + UUID.randomUUID();
        this.customerId = Objects.requireNonNull(customerId);
        this.callSessionId = callSessionId;
        this.authenticationSessionId = authenticationSessionId;
        this.category = Objects.requireNonNull(category);
        this.consumerReference = consumerReference;
        this.status = BillPaymentStatus.REQUESTED;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getTenantId() {
        return tenantId;
    }

    /**
     * Assigned by the workflow service from trusted tenant context before the row is persisted.
     * The column is NOT NULL, so a workflow that forgets to assign a tenant fails loudly rather
     * than writing an unattributed row.
     */
    public void assignTenant(String tenantId) {
        this.tenantId = tenantId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getCallSessionId() {
        return callSessionId;
    }

    public String getAuthenticationSessionId() {
        return authenticationSessionId;
    }

    public BillerCategory getCategory() {
        return category;
    }

    public String getBillerName() {
        return billerName;
    }

    public String getConsumerReference() {
        return consumerReference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public BillPaymentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markVerificationFailed() {
        this.status = BillPaymentStatus.VERIFICATION_FAILED;
    }

    public void markFetched(String billerName, BigDecimal amount, String currency, LocalDate dueDate) {
        this.billerName = billerName;
        this.amount = amount;
        this.currency = currency;
        this.dueDate = dueDate;
        this.status = BillPaymentStatus.FETCHED;
    }

    public void markPaid(String paymentReference) {
        this.paymentReference = paymentReference;
        this.status = BillPaymentStatus.PAID;
    }

    public void markFailed() {
        this.status = BillPaymentStatus.FAILED;
    }

    public void markEscalated() {
        this.status = BillPaymentStatus.ESCALATED;
    }
}
