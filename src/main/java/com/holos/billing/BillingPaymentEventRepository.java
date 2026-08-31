package com.holos.billing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingPaymentEventRepository extends JpaRepository<BillingPaymentEvent, Long> {
    List<BillingPaymentEvent> findByTenantIdOrderByOccurredAtDesc(String tenantId);
    Optional<BillingPaymentEvent> findByIdAndTenantId(Long id, String tenantId);

    /** {@link BillingDunningService} treats "one unresolved event per invoice" as the invariant --
     * a repeated failure against the same invoice retries the existing row ({@link
     * BillingPaymentEvent#retry()}) rather than piling up a new one per attempt. */
    Optional<BillingPaymentEvent> findFirstByInvoiceIdAndResolvedAtIsNull(Long invoiceId);

    /** Whether a tenant has any outstanding failure left -- the gate {@link BillingDunningService}
     * checks before restoring reliability/reactivating an account on a later invoice.paid. */
    boolean existsByTenantIdAndResolvedAtIsNull(String tenantId);

    /** {@link BillingPlanUpgradeService#verifyAndApply} checks this before applying a plan-upgrade
     * payment -- a real Razorpay payment id is unique, so a hit here means this exact payment was
     * already processed (a retried/duplicated client call), not a second real payment. */
    Optional<BillingPaymentEvent> findByTenantIdAndProviderPaymentId(String tenantId, String providerPaymentId);

    /** Not tenant-scoped, unlike every other finder here -- {@link BillingReconciliationService}
     * reconciles against Razorpay's single platform-wide payments feed, which carries no tenant
     * id of its own; a real Razorpay payment id is globally unique regardless of which tenant it
     * belongs to. */
    Optional<BillingPaymentEvent> findByProviderPaymentId(String providerPaymentId);
}
