package com.holos.billing;

import com.holos.metering.UsageComponentTotal;
import com.holos.metering.UsageLedgerQueryService;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates one invoice for one billing period, attaching the real usage quantities
 * {@link UsageLedgerQueryService} reads back from {@code usage_ledger} — the "wired to the Stage 0
 * metering ledger" half of this feature. The amount charged is never derived from those quantities
 * (see {@link BillingPlan}'s javadoc for why); the usage breakdown is attached as Razorpay invoice
 * notes purely so the tenant can see what a period's amount corresponds to.
 */
@Service
public class BillingInvoiceService {

    private static final Logger log = LoggerFactory.getLogger(BillingInvoiceService.class);

    private final BillingInvoiceRepository invoiceRepository;
    private final TenantBillingAccountRepository accountRepository;
    private final RazorpayGatewayPort gateway;
    private final UsageLedgerQueryService usageLedgerQueryService;

    public BillingInvoiceService(
            BillingInvoiceRepository invoiceRepository,
            TenantBillingAccountRepository accountRepository,
            RazorpayGatewayPort gateway,
            UsageLedgerQueryService usageLedgerQueryService
    ) {
        this.invoiceRepository = invoiceRepository;
        this.accountRepository = accountRepository;
        this.gateway = gateway;
        this.usageLedgerQueryService = usageLedgerQueryService;
    }

    @Transactional
    public BillingInvoice generateInvoice(
            String tenantId, Instant periodStart, Instant periodEnd, long amountPaise, String currency, String description
    ) {
        TenantBillingAccount account = accountRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No billing account for tenant: " + tenantId));

        List<UsageComponentTotal> usage = usageLedgerQueryService.breakdownForPeriod(tenantId, periodStart, periodEnd);
        String usageNotes = usage.isEmpty()
                ? "No metered usage recorded for this period."
                : usage.stream()
                        .map(total -> "%s: %s %s".formatted(total.component(), total.quantity().toPlainString(), total.unit()))
                        .collect(Collectors.joining("; "));

        RazorpayInvoiceResult result;
        BillingInvoiceStatus status;
        try {
            result = gateway.createInvoice(account.getRazorpayCustomerId(), description, amountPaise, currency, usageNotes);
            status = BillingInvoiceStatus.ISSUED;
        } catch (RazorpayApiException exception) {
            // Logged, not swallowed -- a FAILED row with no reason anywhere is undebuggable, which
            // is exactly what let a real bug (notes sent as a string; Razorpay requires a
            // dictionary) go unnoticed until tested against the live API.
            log.warn("Razorpay invoice creation failed for tenant={}: {}", tenantId, exception.getMessage());
            result = new RazorpayInvoiceResult(null, null);
            status = BillingInvoiceStatus.FAILED;
        }

        return invoiceRepository.save(new BillingInvoice(
                tenantId, periodStart, periodEnd, amountPaise, currency,
                result.razorpayInvoiceId(), result.shortUrl(), status
        ));
    }

    /**
     * Same as {@link #generateInvoice}, except the amount is never taken from a caller — it's the
     * tenant's own current {@link TenantBillingAccount#getPlan()} priced through {@link
     * BillingPlanPolicy#monthlyAmountPaise}. Closes the correctness gap {@link #generateInvoice}
     * otherwise leaves open for the common case: nothing before this method ever checked that an
     * invoiced amount actually matched the plan a tenant is paying for, so a caller-supplied
     * {@code amountPaise} could silently drift from {@link BillingPlanPolicy} (a stale price, a
     * copy-paste from the wrong plan) with no invoice-time signal that anything was wrong.
     */
    @Transactional
    public BillingInvoice generateSubscriptionInvoice(String tenantId, Instant periodStart, Instant periodEnd) {
        TenantBillingAccount account = accountRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No billing account for tenant: " + tenantId));
        long amountPaise = BillingPlanPolicy.monthlyAmountPaise(account.getPlan());
        String description = account.getPlan() + " subscription (" + periodStart + " to " + periodEnd + ")";
        return generateInvoice(tenantId, periodStart, periodEnd, amountPaise, "INR", description);
    }

    @Transactional(readOnly = true)
    public List<BillingInvoice> list(String tenantId) {
        return invoiceRepository.findByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    @Transactional
    public BillingInvoice retry(String tenantId, Long invoiceId) {
        BillingInvoice invoice = invoiceRepository.findByIdAndTenantId(invoiceId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found: " + invoiceId));
        TenantBillingAccount account = accountRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No billing account for tenant: " + tenantId));
        List<UsageComponentTotal> usage = usageLedgerQueryService.breakdownForPeriod(
                tenantId, invoice.getPeriodStart(), invoice.getPeriodEnd());
        String usageNotes = usage.isEmpty() ? "No metered usage recorded for this period." : usage.stream()
                .map(total -> "%s: %s %s".formatted(total.component(), total.quantity().toPlainString(), total.unit()))
                .collect(Collectors.joining("; "));
        try {
            RazorpayInvoiceResult result = gateway.createInvoice(account.getRazorpayCustomerId(), "Retry invoice",
                    invoice.getAmountPaise(), invoice.getCurrency(), usageNotes);
            invoice.markIssued(result.razorpayInvoiceId(), result.shortUrl());
        } catch (RazorpayApiException exception) {
            log.warn("Razorpay invoice retry failed for tenant={} invoiceId={}: {}",
                    tenantId, invoiceId, exception.getMessage());
            invoice.markFailed();
        }
        return invoice;
    }
}
