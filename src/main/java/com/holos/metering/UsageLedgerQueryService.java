package com.holos.metering;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Reads {@code usage_ledger} back out per call — deliberately a <em>quantity</em> breakdown, not a
 * <em>cost</em> one. {@link UsageLedgerEntry} javadoc calls the ledger "the local source of truth
 * for billing," but that only means the raw quantities (STT minutes, LLM tokens, and so on) are
 * captured durably — there is no price-per-{@link UsageComponent} rate anywhere in this codebase
 * today, no pricing table, no rate config class, nothing to multiply a quantity by. Checked this
 * against the actual code before building a "cost-per-call breakdown" that would have had to
 * fabricate a number: naming the gap and returning real quantities is the honest version; inventing
 * a plausible-looking rate table to produce a currency figure would not be.
 */
@Service
public class UsageLedgerQueryService {

    private final UsageLedgerRepository repository;

    public UsageLedgerQueryService(UsageLedgerRepository repository) {
        this.repository = repository;
    }

    /** One row per {@link UsageComponent} actually recorded for this call, summed across every event. */
    public List<UsageComponentTotal> breakdownForCall(String tenantId, String callId) {
        return summarize(repository.findByTenantIdAndCallId(tenantId, callId));
    }

    /**
     * One row per {@link UsageComponent} across every call for a tenant within a billing period —
     * the real quantities {@code com.holos.billing.BillingInvoiceService} attaches to an invoice.
     * Still a quantity breakdown, not a cost one, for the same reason {@link #breakdownForCall}
     * already documents: there is no price-per-component rate anywhere in this codebase to
     * multiply by.
     */
    public List<UsageComponentTotal> breakdownForPeriod(String tenantId, Instant periodStart, Instant periodEnd) {
        return summarize(repository.findByTenantIdAndOccurredAtBetween(tenantId, periodStart, periodEnd));
    }

    private List<UsageComponentTotal> summarize(List<UsageLedgerEntry> entries) {
        Map<UsageComponent, List<UsageLedgerEntry>> byComponent = entries.stream()
                .collect(Collectors.groupingBy(UsageLedgerEntry::getComponent));

        return byComponent.entrySet().stream()
                .map(entry -> new UsageComponentTotal(
                        entry.getKey(),
                        entry.getValue().stream()
                                .map(UsageLedgerEntry::getQuantity)
                                .reduce(BigDecimal.ZERO, BigDecimal::add),
                        // A component's unit is fixed by whatever recorded it (e.g. STT is always
                        // "min"); taking the first entry's unit is safe rather than arbitrary.
                        entry.getValue().get(0).getUnit()
                ))
                .sorted(Comparator.comparing(UsageComponentTotal::component))
                .toList();
    }
}
