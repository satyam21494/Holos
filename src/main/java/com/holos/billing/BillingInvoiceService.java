package com.holos.billing;

import com.holos.metering.UsageComponentTotal;
import com.holos.metering.UsageLedgerQueryService;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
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
    private final BillingOverageRepository overageRepository;
    private final ApplicationEventPublisher eventPublisher;

    public BillingInvoiceService(
            BillingInvoiceRepository invoiceRepository,
            TenantBillingAccountRepository accountRepository,
            RazorpayGatewayPort gateway,
            UsageLedgerQueryService usageLedgerQueryService,
            BillingOverageRepository overageRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.invoiceRepository = invoiceRepository;
        this.accountRepository = accountRepository;
        this.gateway = gateway;
        this.usageLedgerQueryService = usageLedgerQueryService;
        this.overageRepository = overageRepository;
        this.eventPublisher = eventPublisher;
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

        long taxPaise = BillingTaxPolicy.taxPaise(amountPaise);
        long totalPaise = amountPaise + taxPaise;
        RazorpayInvoiceResult result;
        BillingInvoiceStatus status;
        try {
            result = gateway.createInvoice(account.getRazorpayCustomerId(), description, totalPaise, currency, usageNotes);
            status = BillingInvoiceStatus.ISSUED;
        } catch (RazorpayApiException exception) {
            // Logged, not swallowed -- a FAILED row with no reason anywhere is undebuggable, which
            // is exactly what let a real bug (notes sent as a string; Razorpay requires a
            // dictionary) go unnoticed until tested against the live API.
            log.warn("Razorpay invoice creation failed for tenant={}: {}", tenantId, exception.getMessage());
            result = new RazorpayInvoiceResult(null, null);
            status = BillingInvoiceStatus.FAILED;
        }

        BillingInvoice invoice = invoiceRepository.save(new BillingInvoice(
                tenantId, periodStart, periodEnd, amountPaise, taxPaise, currency,
                result.razorpayInvoiceId(), result.shortUrl(), status
        ));
        if (status == BillingInvoiceStatus.ISSUED) {
            // AFTER_COMMIT-listened (see BillingInvoiceNotificationService) -- if this transaction
            // later rolls back, the email is never sent for an invoice that doesn't durably exist.
            eventPublisher.publishEvent(new InvoiceIssuedEvent(invoice.getId(), tenantId));
        }
        return invoice;
    }

    /**
     * Same as {@link #generateInvoice}, except the base amount is never taken from a caller — it's
     * the tenant's own current {@link TenantBillingAccount#getPlan()} priced through {@link
     * BillingPlanPolicy#monthlyAmountPaise}, plus any real, unbilled overage ({@link
     * BillingOverage#getAmountPaise()}) accumulated since the last subscription invoice. Closes two
     * correctness gaps {@link #generateInvoice} otherwise leaves open: nothing before this method
     * ever checked that an invoiced amount actually matched the plan a tenant is paying for (a
     * caller-supplied {@code amountPaise} could silently drift from {@link BillingPlanPolicy}), and
     * {@link BillingOverage} used to be purely informational — flagged, never actually billed.
     * Every OPEN or ACKNOWLEDGED overage gets folded in and marked {@code INVOICED} against this
     * invoice's id; a WAIVED one never is.
     */
    @Transactional
    public BillingInvoice generateSubscriptionInvoice(String tenantId, Instant periodStart, Instant periodEnd) {
        TenantBillingAccount account = accountRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No billing account for tenant: " + tenantId));
        List<BillingOverage> billableOverages = overageRepository.findByTenantIdAndStatusIn(
                tenantId, List.of(BillingOverageStatus.OPEN, BillingOverageStatus.ACKNOWLEDGED));
        long overageTotalPaise = billableOverages.stream().mapToLong(BillingOverage::getAmountPaise).sum();
        long planPricePaise = BillingPlanPolicy.monthlyAmountPaise(account.getPlan());
        long amountPaise = planPricePaise + overageTotalPaise;

        String description = account.getPlan() + " subscription (" + periodStart + " to " + periodEnd + ")"
                + (billableOverages.isEmpty() ? "" : ", includes " + billableOverages.size() + " overage charge(s)");
        BillingInvoice invoice = generateInvoice(tenantId, periodStart, periodEnd, amountPaise, "INR", description);
        billableOverages.forEach(overage -> overage.markInvoiced(invoice.getId()));
        return invoice;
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
                    invoice.getTotalAmountPaise(), invoice.getCurrency(), usageNotes);
            invoice.markIssued(result.razorpayInvoiceId(), result.shortUrl());
            eventPublisher.publishEvent(new InvoiceIssuedEvent(invoice.getId(), tenantId));
        } catch (RazorpayApiException exception) {
            log.warn("Razorpay invoice retry failed for tenant={} invoiceId={}: {}",
                    tenantId, invoiceId, exception.getMessage());
            invoice.markFailed();
        }
        return invoice;
    }
}
