package com.holos.billing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingOverageRepository extends JpaRepository<BillingOverage, Long> {
    List<BillingOverage> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<BillingOverage> findByTenantIdAndPeriodStartAndMetricAndStatus(
            String tenantId, Instant periodStart, BillingLimitMetric metric, BillingOverageStatus status);
    Optional<BillingOverage> findByIdAndTenantId(Long id, String tenantId);

    /** The unbilled overage charges {@link BillingInvoiceService#generateSubscriptionInvoice} sums
     * on top of the plan price -- an ACKNOWLEDGED overage still owes money (acknowledging is just
     * "the tenant has seen this," not "this is waived"); only WAIVED and already-INVOICED rows are
     * excluded. */
    List<BillingOverage> findByTenantIdAndStatusIn(String tenantId, List<BillingOverageStatus> statuses);

    /** The overage line items {@link InvoicePdfService} itemizes on a rendered invoice PDF --
     * every overage {@link BillingInvoiceService#generateSubscriptionInvoice} actually billed
     * against this specific invoice. */
    List<BillingOverage> findByInvoiceId(Long invoiceId);
}
