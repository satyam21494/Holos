package com.bankvoiceagent.billpay;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BillDetails(
        String billerName,
        BigDecimal amount,
        String currency,
        LocalDate dueDate
) {
}
