package com.holos.billing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingRefundRepository extends JpaRepository<BillingRefund, Long> {
    List<BillingRefund> findByTenantIdOrderByOccurredAtDesc(String tenantId);

    /** The check {@link BillingReconciliationService} runs to see whether a Razorpay payment
     * showing a real {@code amount_refunded} has a matching local refund record at all -- not
     * tenant-scoped, same reason as the other reconciliation-facing finders. */
    List<BillingRefund> findByRazorpayPaymentId(String razorpayPaymentId);
}
