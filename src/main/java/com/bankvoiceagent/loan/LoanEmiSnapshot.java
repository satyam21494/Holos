package com.bankvoiceagent.loan;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanEmiSnapshot(
        String maskedLoanAccountNumber,
        String productName,
        BigDecimal outstandingPrincipal,
        BigDecimal nextEmiAmount,
        LocalDate nextDueDate,
        String currency
) {
}
