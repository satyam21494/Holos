package com.bankvoiceagent.balance;

import java.math.BigDecimal;

public record AccountBalance(
        String maskedAccountNumber,
        BigDecimal availableBalance,
        BigDecimal ledgerBalance,
        String currency
) {
}
