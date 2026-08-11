package com.bankvoiceagent.loan;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record LoanEmiInquiryResponse(
        String inquiryId,
        String customerId,
        LoanEmiInquiryStatus status,
        String loanType,
        String maskedLoanAccountNumber,
        String productName,
        BigDecimal outstandingPrincipal,
        BigDecimal nextEmiAmount,
        LocalDate nextDueDate,
        String currency,
        String message,
        Instant createdAt
) {

    static LoanEmiInquiryResponse from(LoanEmiInquiryCase inquiryCase, String message) {
        return new LoanEmiInquiryResponse(
                inquiryCase.getInquiryId(),
                inquiryCase.getCustomerId(),
                inquiryCase.getStatus(),
                inquiryCase.getLoanType(),
                inquiryCase.getMaskedLoanAccountNumber(),
                inquiryCase.getProductName(),
                inquiryCase.getOutstandingPrincipal(),
                inquiryCase.getNextEmiAmount(),
                inquiryCase.getNextDueDate(),
                inquiryCase.getCurrency(),
                message,
                inquiryCase.getCreatedAt()
        );
    }
}
