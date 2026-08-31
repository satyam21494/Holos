package com.holos.billing;

import com.holos.observability.OperationalMetrics;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Refunds a real, previously-SUCCEEDED {@link BillingPaymentEvent} through Razorpay's own Refunds
 * API — the piece that was entirely missing before: refunds could only ever be issued by hand
 * directly in the Razorpay dashboard, with nothing in Holos itself recording that they happened.
 * Only a payment {@link BillingPlanUpgradeService} recorded with a real {@code amountPaise} can be
 * refunded through here — a payment event predating that field, or one the admin-facing manual
 * record endpoint created, has nothing this service can safely refund against.
 */
@Service
public class BillingRefundService {

    private final RazorpayGatewayPort gateway;
    private final BillingRefundRepository refundRepository;
    private final BillingPaymentEventRepository paymentEventRepository;
    private final OperationalMetrics operationalMetrics;

    public BillingRefundService(
            RazorpayGatewayPort gateway,
            BillingRefundRepository refundRepository,
            BillingPaymentEventRepository paymentEventRepository,
            OperationalMetrics operationalMetrics
    ) {
        this.gateway = gateway;
        this.refundRepository = refundRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.operationalMetrics = operationalMetrics;
    }

    @Transactional
    public BillingRefund refund(String tenantId, RefundPaymentRequest request, String requestedBy) {
        BillingPaymentEvent event = paymentEventRepository.findByIdAndTenantId(request.paymentEventId(), tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Payment event not found: " + request.paymentEventId()));
        if (event.getStatus() != BillingPaymentStatus.SUCCEEDED) {
            throw new IllegalArgumentException(
                    "Only a SUCCEEDED payment can be refunded (payment " + request.paymentEventId()
                            + " is " + event.getStatus() + ")");
        }
        if (event.getProviderPaymentId() == null || event.getProviderPaymentId().isBlank()) {
            throw new IllegalArgumentException(
                    "Payment event " + request.paymentEventId() + " has no provider payment id to refund");
        }
        if (event.getAmountPaise() == null) {
            throw new IllegalArgumentException(
                    "Payment event " + request.paymentEventId() + " has no recorded amount to refund against");
        }
        long amountToRefund = request.amountPaise() != null ? request.amountPaise() : event.getAmountPaise();
        if (amountToRefund <= 0 || amountToRefund > event.getAmountPaise()) {
            throw new IllegalArgumentException(
                    "Refund amount must be between 1 and the original payment amount (" + event.getAmountPaise() + " paise)");
        }

        RazorpayRefundResult result;
        try {
            result = gateway.refundPayment(event.getProviderPaymentId(), amountToRefund, request.reason());
        } catch (RazorpayApiException ex) {
            // Recorded rather than thrown -- the same "a FAILED row, not a bubbled exception that
            // would roll the whole transaction back and lose the audit trail" discipline
            // BillingInvoiceService#generateInvoice already follows for a gateway failure.
            operationalMetrics.recordBillingRefund(tenantId, "failed");
            return refundRepository.save(new BillingRefund(tenantId, event.getId(), event.getProviderPaymentId(),
                    null, amountToRefund, request.reason(), BillingRefundStatus.FAILED, requestedBy));
        }
        if (result.refundId() == null) {
            // Same reasoning as CheckoutService#createOrder / BillingPlanUpgradeService#createOrder:
            // under the mock gateway, no real refund exists -- fail loudly rather than record a
            // fabricated success. Deliberately thrown, not recorded as FAILED: this is a
            // configuration problem (the gateway isn't real), not a real refund attempt that Razorpay
            // rejected.
            throw new CheckoutProviderNotConfiguredException();
        }
        BillingRefund refund = new BillingRefund(tenantId, event.getId(), event.getProviderPaymentId(),
                result.refundId(), amountToRefund, request.reason(), BillingRefundStatus.SUCCEEDED, requestedBy);
        operationalMetrics.recordBillingRefund(tenantId, "succeeded");
        return refundRepository.save(refund);
    }

    @Transactional(readOnly = true)
    public List<BillingRefund> list(String tenantId) {
        return refundRepository.findByTenantIdOrderByOccurredAtDesc(tenantId);
    }
}
