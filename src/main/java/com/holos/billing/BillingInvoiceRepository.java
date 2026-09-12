package com.holos.billing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingInvoiceRepository extends JpaRepository<BillingInvoice, Long> {

    List<BillingInvoice> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<BillingInvoice> findByIdAndTenantId(Long id, String tenantId);

    /** The lookup {@code RazorpayWebhookService} uses -- a webhook event carries only Razorpay's own
     * invoice id, never Holos's internal one. */
    Optional<BillingInvoice> findByRazorpayInvoiceId(String razorpayInvoiceId);

    /** {@link BillingReconciliationService}'s other local-lookup path -- a subscription invoice's
     * payment is recorded here (via {@link BillingInvoice#markPaid}) rather than as a {@link
     * BillingPaymentEvent}, unlike a plan-upgrade payment. Not tenant-scoped, for the same reason
     * {@link BillingPaymentEventRepository#findByProviderPaymentId} isn't. */
    Optional<BillingInvoice> findByRazorpayPaymentId(String razorpayPaymentId);
}
