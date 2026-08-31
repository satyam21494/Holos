package com.holos.billing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One merged, time-ordered view across every real billing event this package already tracks
 * separately (plan changes, payments, invoices, overages, refunds) — the operability gap a support
 * agent or a tenant admin otherwise has to close by hand across five separate endpoints to answer
 * "what actually happened on this tenant's billing." Read-only and purely a projection: nothing
 * here writes state, it only reassembles what the individual services already recorded.
 */
@Service
public class BillingTimelineService {

    private final BillingPlanChangeService planChangeService;
    private final BillingPaymentEventService paymentEventService;
    private final BillingInvoiceService invoiceService;
    private final BillingLimitService limitService;
    private final BillingRefundService refundService;

    public BillingTimelineService(
            BillingPlanChangeService planChangeService,
            BillingPaymentEventService paymentEventService,
            BillingInvoiceService invoiceService,
            BillingLimitService limitService,
            BillingRefundService refundService
    ) {
        this.planChangeService = planChangeService;
        this.paymentEventService = paymentEventService;
        this.invoiceService = invoiceService;
        this.limitService = limitService;
        this.refundService = refundService;
    }

    @Transactional(readOnly = true)
    public List<BillingTimelineEntry> timeline(String tenantId) {
        List<BillingTimelineEntry> entries = new ArrayList<>();

        for (BillingPlanChange change : planChangeService.list(tenantId)) {
            entries.add(new BillingTimelineEntry(BillingTimelineEntryType.PLAN_CHANGE, change.getCreatedAt(),
                    describe(change.getFromPlan()) + " -> " + change.getToPlan() + ": " + change.getReason(),
                    BillingPlanChangeResponse.from(change)));
        }
        for (BillingPaymentEvent event : paymentEventService.list(tenantId)) {
            entries.add(new BillingTimelineEntry(BillingTimelineEntryType.PAYMENT, event.getOccurredAt(),
                    event.getProvider() + " payment " + event.getStatus()
                            + (event.getAmountPaise() != null ? " (" + event.getAmountPaise() + " paise)" : ""),
                    BillingPaymentEventResponse.from(event)));
        }
        for (BillingInvoice invoice : invoiceService.list(tenantId)) {
            entries.add(new BillingTimelineEntry(BillingTimelineEntryType.INVOICE, invoice.getCreatedAt(),
                    "Invoice " + invoice.getStatus() + " for " + invoice.getTotalAmountPaise() + " paise",
                    BillingInvoiceResponse.from(invoice)));
        }
        for (BillingOverage overage : limitService.overages(tenantId)) {
            entries.add(new BillingTimelineEntry(BillingTimelineEntryType.OVERAGE, overage.getCreatedAt(),
                    overage.getMetric() + " overage " + overage.getStatus() + " (" + overage.getAmountPaise() + " paise)",
                    BillingOverageResponse.from(overage)));
        }
        for (BillingRefund refund : refundService.list(tenantId)) {
            entries.add(new BillingTimelineEntry(BillingTimelineEntryType.REFUND, refund.getOccurredAt(),
                    "Refund " + refund.getStatus() + " for " + refund.getAmountPaise() + " paise",
                    BillingRefundResponse.from(refund)));
        }

        entries.sort(Comparator.comparing(BillingTimelineEntry::occurredAt).reversed());
        return entries;
    }

    private static String describe(BillingPlan plan) {
        return plan == null ? "(new account)" : plan.toString();
    }
}
