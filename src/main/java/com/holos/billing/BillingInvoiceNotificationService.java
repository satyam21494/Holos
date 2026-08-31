package com.holos.billing;

import com.holos.metering.UsageComponentTotal;
import com.holos.metering.UsageLedgerQueryService;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import java.time.format.DateTimeFormatter;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Emails a tenant their invoice as a PDF attachment once it's genuinely ISSUED — the "PDF +
 * email" gap named in {@code docs/production-launch-roadmap.md}'s Part 3 (no SMTP integration
 * existed anywhere in this codebase before {@link EmailPort}). Listens for {@link
 * InvoiceIssuedEvent} rather than being called directly by {@link BillingInvoiceService}, and only
 * {@code AFTER_COMMIT} -- an invoice generated inside a transaction that later rolls back (a bug
 * elsewhere in the same request) must never trigger an email about an invoice that doesn't
 * durably exist.
 *
 * <p>Deliberately synchronous, not {@code @Async} -- this codebase has no async infrastructure
 * anywhere ({@code @EnableAsync} is not used once), and adding a thread pool + async error
 * handling just for this one notification path would be new, untested machinery for a
 * best-effort side effect. The real cost this trades away is added latency on whatever request
 * triggered the invoice (an admin's manual {@code POST /invoices} call, or {@link
 * BillingRenewalJob}'s own sweep thread) while the email sends -- acceptable for a low-volume,
 * non-latency-sensitive path; revisit if invoice volume ever makes that real.
 *
 * <p>A failure here (PDF rendering, email delivery) is logged and swallowed, never rethrown -- the
 * invoice itself already committed successfully; a notification failure is a real, separate
 * problem that must not look like the invoice itself failed.
 */
@Component
public class BillingInvoiceNotificationService {

    private static final Logger log = LoggerFactory.getLogger(BillingInvoiceNotificationService.class);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneOffset.UTC);

    private final BillingInvoiceRepository invoiceRepository;
    private final BillingOverageRepository overageRepository;
    private final UsageLedgerQueryService usageLedgerQueryService;
    private final TenantOnboardingService tenantOnboardingService;
    private final InvoicePdfService pdfService;
    private final EmailPort emailPort;

    public BillingInvoiceNotificationService(
            BillingInvoiceRepository invoiceRepository,
            BillingOverageRepository overageRepository,
            UsageLedgerQueryService usageLedgerQueryService,
            TenantOnboardingService tenantOnboardingService,
            InvoicePdfService pdfService,
            EmailPort emailPort
    ) {
        this.invoiceRepository = invoiceRepository;
        this.overageRepository = overageRepository;
        this.usageLedgerQueryService = usageLedgerQueryService;
        this.tenantOnboardingService = tenantOnboardingService;
        this.pdfService = pdfService;
        this.emailPort = emailPort;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInvoiceIssued(InvoiceIssuedEvent event) {
        try {
            BillingInvoice invoice = invoiceRepository.findById(event.invoiceId()).orElse(null);
            if (invoice == null) {
                log.warn("InvoiceIssuedEvent for invoiceId={} but no such invoice exists anymore", event.invoiceId());
                return;
            }
            TenantResponse tenant = tenantOnboardingService.get(event.tenantId());
            List<UsageComponentTotal> usage = usageLedgerQueryService.breakdownForPeriod(
                    event.tenantId(), invoice.getPeriodStart(), invoice.getPeriodEnd());
            List<BillingOverage> overages = overageRepository.findByInvoiceId(invoice.getId());

            byte[] pdf = pdfService.renderInvoicePdf(invoice, tenant.displayName(), tenant.ownerEmail(), usage, overages);
            String subject = "Holos Invoice - " + DATE_FORMAT.format(invoice.getPeriodStart())
                    + " to " + DATE_FORMAT.format(invoice.getPeriodEnd());
            String body = "Dear " + tenant.displayName() + ",\n\n"
                    + "Your Holos invoice for the period " + DATE_FORMAT.format(invoice.getPeriodStart())
                    + " to " + DATE_FORMAT.format(invoice.getPeriodEnd()) + " is attached.\n\n"
                    + "Total: Rs. " + String.format("%,.2f", invoice.getTotalAmountPaise() / 100.0) + "\n\n"
                    + "Thank you for using Holos.";
            emailPort.send(tenant.ownerEmail(), subject, body,
                    new EmailAttachment("holos-invoice-" + invoice.getId() + ".pdf", pdf, "application/pdf"));
        } catch (RuntimeException ex) {
            // Best-effort notification -- the invoice itself is already durably saved; a failure
            // here (PDF rendering, SMTP delivery, a missing tenant) must not look like the invoice
            // generation itself failed, and must not propagate into whatever unrelated code path
            // happens to run next on this thread.
            log.warn("Failed to send invoice notification email for tenant={} invoiceId={}: {}",
                    event.tenantId(), event.invoiceId(), ex.getMessage());
        }
    }
}
