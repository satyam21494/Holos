package com.holos.billing;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compares Holos's own billing records against Razorpay's real payments feed ({@link
 * RazorpayGatewayPort#listPayments}) — the actual ground truth for what money moved, not
 * whatever Holos's own database believes happened. Closes the "live reconciliation dashboard"
 * gap named in {@code docs/production-launch-roadmap.md}'s Part 3: previously nothing ever
 * checked that a real Razorpay payment had a matching local record, or that a refund issued by
 * hand in the Razorpay dashboard (bypassing {@link BillingRefundService}) got recorded anywhere.
 *
 * <p>Only {@code captured} and {@code refunded} payments are checked — a {@code created}/{@code
 * authorized}/{@code failed} payment never actually captured money, so there is nothing for a
 * local record to have missed. Under the default mock gateway, {@link RazorpayGatewayPort#
 * listPayments} returns an empty list (there is no real Razorpay account to reconcile against),
 * so a reconciliation run reports zero payments checked rather than erroring — the correct,
 * honest result for a tenant that hasn't gone live yet.
 */
@Service
public class BillingReconciliationService {

    private static final Set<String> RECONCILABLE_STATUSES = Set.of("captured", "refunded");

    private final RazorpayGatewayPort gateway;
    private final BillingPaymentEventRepository paymentEventRepository;
    private final BillingInvoiceRepository invoiceRepository;
    private final BillingRefundRepository refundRepository;

    public BillingReconciliationService(
            RazorpayGatewayPort gateway,
            BillingPaymentEventRepository paymentEventRepository,
            BillingInvoiceRepository invoiceRepository,
            BillingRefundRepository refundRepository
    ) {
        this.gateway = gateway;
        this.paymentEventRepository = paymentEventRepository;
        this.invoiceRepository = invoiceRepository;
        this.refundRepository = refundRepository;
    }

    @Transactional(readOnly = true)
    public BillingReconciliationReport reconcile(Instant from, Instant to) {
        List<RazorpayPaymentRecord> payments = gateway.listPayments(from, to);
        List<BillingReconciliationDiscrepancy> discrepancies = new ArrayList<>();

        for (RazorpayPaymentRecord payment : payments) {
            if (!RECONCILABLE_STATUSES.contains(payment.status())) {
                continue;
            }

            Optional<BillingPaymentEvent> event = paymentEventRepository.findByProviderPaymentId(payment.paymentId());
            Optional<BillingInvoice> invoice = invoiceRepository.findByRazorpayPaymentId(payment.paymentId());

            if (event.isEmpty() && invoice.isEmpty()) {
                discrepancies.add(new BillingReconciliationDiscrepancy(
                        payment.paymentId(), null, BillingReconciliationDiscrepancyType.MISSING_LOCALLY,
                        "Razorpay shows a " + payment.status() + " payment with no matching local record at all",
                        payment.amountPaise(), null));
                continue;
            }

            String tenantId = event.map(BillingPaymentEvent::getTenantId)
                    .orElseGet(() -> invoice.map(BillingInvoice::getTenantId).orElse(null));
            Long localAmountPaise = event.map(BillingPaymentEvent::getAmountPaise)
                    .orElseGet(() -> invoice.map(BillingInvoice::getTotalAmountPaise).orElse(null));

            if (localAmountPaise != null && localAmountPaise != payment.amountPaise()) {
                discrepancies.add(new BillingReconciliationDiscrepancy(
                        payment.paymentId(), tenantId, BillingReconciliationDiscrepancyType.AMOUNT_MISMATCH,
                        "Local record shows " + localAmountPaise + " paise; Razorpay shows " + payment.amountPaise() + " paise",
                        payment.amountPaise(), localAmountPaise));
            }

            if (payment.amountRefundedPaise() > 0) {
                long localRefundTotalPaise = refundRepository.findByRazorpayPaymentId(payment.paymentId())
                        .stream().filter(refund -> refund.getStatus() == BillingRefundStatus.SUCCEEDED)
                        .mapToLong(BillingRefund::getAmountPaise).sum();
                if (localRefundTotalPaise < payment.amountRefundedPaise()) {
                    discrepancies.add(new BillingReconciliationDiscrepancy(
                            payment.paymentId(), tenantId, BillingReconciliationDiscrepancyType.UNRECORDED_REFUND,
                            "Razorpay shows " + payment.amountRefundedPaise() + " paise refunded; only "
                                    + localRefundTotalPaise + " paise recorded locally (a dashboard refund bypassing BillingRefundService?)",
                            payment.amountRefundedPaise(), localRefundTotalPaise));
                }
            }
        }

        return new BillingReconciliationReport(Instant.now(), from, to, payments.size(), discrepancies);
    }
}
