package com.bankvoiceagent.loan;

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
@Table(name = "loan_emi_inquiry_cases")
public class LoanEmiInquiryCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 80)
    private String inquiryId;

    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;

    @Column(nullable = false, length = 120)
    private String customerId;

    @Column(length = 120)
    private String callSessionId;

    @Column(length = 80)
    private String authenticationSessionId;

    @Column(nullable = false, length = 40)
    private String loanType;

    @Column(length = 40)
    private String maskedLoanAccountNumber;

    @Column(length = 80)
    private String productName;

    @Column(precision = 19, scale = 2)
    private BigDecimal outstandingPrincipal;

    @Column(precision = 19, scale = 2)
    private BigDecimal nextEmiAmount;

    private LocalDate nextDueDate;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LoanEmiInquiryStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected LoanEmiInquiryCase() {
    }

    public LoanEmiInquiryCase(
            String customerId,
            String callSessionId,
            String authenticationSessionId,
            String loanType
    ) {
        this.inquiryId = "loan_" + UUID.randomUUID();
        this.customerId = Objects.requireNonNull(customerId);
        this.callSessionId = callSessionId;
        this.authenticationSessionId = authenticationSessionId;
        this.loanType = Objects.requireNonNull(loanType);
        this.status = LoanEmiInquiryStatus.REQUESTED;
    }

    public LoanEmiInquiryCase(String customerId, String callSessionId, String loanType) {
        this(customerId, callSessionId, null, loanType);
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

    public String getInquiryId() {
        return inquiryId;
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

    public String getLoanType() {
        return loanType;
    }

    public String getMaskedLoanAccountNumber() {
        return maskedLoanAccountNumber;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getOutstandingPrincipal() {
        return outstandingPrincipal;
    }

    public BigDecimal getNextEmiAmount() {
        return nextEmiAmount;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public String getCurrency() {
        return currency;
    }

    public LoanEmiInquiryStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markVerificationFailed() {
        this.status = LoanEmiInquiryStatus.VERIFICATION_FAILED;
    }

    public void markCompleted(LoanEmiSnapshot snapshot) {
        this.maskedLoanAccountNumber = snapshot.maskedLoanAccountNumber();
        this.productName = snapshot.productName();
        this.outstandingPrincipal = snapshot.outstandingPrincipal();
        this.nextEmiAmount = snapshot.nextEmiAmount();
        this.nextDueDate = snapshot.nextDueDate();
        this.currency = snapshot.currency();
        this.status = LoanEmiInquiryStatus.COMPLETED;
    }
}
