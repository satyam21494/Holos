package com.bankvoiceagent.billpay;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BillPaymentResponse(
        String caseId,
        String customerId,
        BillerCategory category,
        String billerName,
        String consumerReference,
        BigDecimal amount,
        String currency,
        LocalDate dueDate,
        String paymentReference,
        BillPaymentStatus status,
        String message,
        Instant createdAt
) {

    static BillPaymentResponse from(BillPaymentCase billPaymentCase, String message) {
        return new BillPaymentResponse(
                billPaymentCase.getCaseId(),
                billPaymentCase.getCustomerId(),
                billPaymentCase.getCategory(),
                billPaymentCase.getBillerName(),
                billPaymentCase.getConsumerReference(),
                billPaymentCase.getAmount(),
                billPaymentCase.getCurrency(),
                billPaymentCase.getDueDate(),
                billPaymentCase.getPaymentReference(),
                billPaymentCase.getStatus(),
                message,
                billPaymentCase.getCreatedAt()
        );
    }
}
