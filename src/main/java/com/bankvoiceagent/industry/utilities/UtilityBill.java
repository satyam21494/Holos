package com.bankvoiceagent.industry.utilities;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A customer's current bill.
 *
 * <p>{@code estimated} matters more than it looks. A bill raised from an estimated read rather than
 * an actual one is the single most common billing complaint, and a customer told only the amount
 * will ask why it is high. Saying it is estimated up front answers that, and points them at the
 * meter-reading workflow which can correct it.
 *
 * @param previousConsumption prior period's consumption, for the "why is it higher" question
 */
public record UtilityBill(
        String billReference,
        BigDecimal amount,
        String currency,
        LocalDate issuedOn,
        LocalDate dueOn,
        BillStatus status,
        boolean estimated,
        Long consumption,
        Long previousConsumption
) {
}
