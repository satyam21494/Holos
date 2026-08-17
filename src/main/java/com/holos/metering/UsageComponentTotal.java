package com.holos.metering;

import java.math.BigDecimal;

/** One call's summed quantity for a single {@link UsageComponent} — see {@link UsageLedgerQueryService}. */
public record UsageComponentTotal(UsageComponent component, BigDecimal quantity, String unit) {
}
