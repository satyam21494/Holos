package com.bankvoiceagent.balance;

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
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "balance_inquiry_cases")
public class BalanceInquiryCase {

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
    private String accountType;

    @Column(length = 40)
    private String maskedAccountNumber;

    @Column(precision = 19, scale = 2)
    private BigDecimal availableBalance;

    @Column(precision = 19, scale = 2)
    private BigDecimal ledgerBalance;

    @Column(length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private BalanceInquiryStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected BalanceInquiryCase() {
    }

    public BalanceInquiryCase(
            String customerId,
            String callSessionId,
            String authenticationSessionId,
            String accountType
    ) {
        this.inquiryId = "bal_" + UUID.randomUUID();
        this.customerId = Objects.requireNonNull(customerId);
        this.callSessionId = callSessionId;
        this.authenticationSessionId = authenticationSessionId;
        this.accountType = Objects.requireNonNull(accountType);
        this.status = BalanceInquiryStatus.REQUESTED;
    }

    public BalanceInquiryCase(String customerId, String callSessionId, String accountType) {
        this(customerId, callSessionId, null, accountType);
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

    public String getAccountType() {
        return accountType;
    }

    public String getMaskedAccountNumber() {
        return maskedAccountNumber;
    }

    public BigDecimal getAvailableBalance() {
        return availableBalance;
    }

    public BigDecimal getLedgerBalance() {
        return ledgerBalance;
    }

    public String getCurrency() {
        return currency;
    }

    public BalanceInquiryStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markVerificationFailed() {
        this.status = BalanceInquiryStatus.VERIFICATION_FAILED;
    }

    public void markCompleted(AccountBalance balance) {
        this.maskedAccountNumber = balance.maskedAccountNumber();
        this.availableBalance = balance.availableBalance();
        this.ledgerBalance = balance.ledgerBalance();
        this.currency = balance.currency();
        this.status = BalanceInquiryStatus.COMPLETED;
    }
}
