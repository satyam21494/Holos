package com.bankvoiceagent.balance;

import java.math.BigDecimal;
import java.time.Instant;

public record BalanceInquiryResponse(
        String inquiryId,
        String customerId,
        BalanceInquiryStatus status,
        String accountType,
        String maskedAccountNumber,
        BigDecimal availableBalance,
        BigDecimal ledgerBalance,
        String currency,
        String message,
        Instant createdAt
) {

    static BalanceInquiryResponse from(BalanceInquiryCase inquiryCase, String message) {
        return new BalanceInquiryResponse(
                inquiryCase.getInquiryId(),
                inquiryCase.getCustomerId(),
                inquiryCase.getStatus(),
                inquiryCase.getAccountType(),
                inquiryCase.getMaskedAccountNumber(),
                inquiryCase.getAvailableBalance(),
                inquiryCase.getLedgerBalance(),
                inquiryCase.getCurrency(),
                message,
                inquiryCase.getCreatedAt()
        );
    }
}
