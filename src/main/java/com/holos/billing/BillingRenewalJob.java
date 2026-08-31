package com.holos.billing;

import com.holos.tenant.TenantResponse;
import com.holos.tenant.TenantOnboardingService;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The real recurring-billing engine: without this, {@link BillingInvoiceService#
 * generateSubscriptionInvoice} only ever ran when a human called it, and {@code cancelAtPeriodEnd}
 * (see {@link BillingController#cancelAtPeriodEnd}) had nothing to actually act on it. A periodic
 * sweep (default hourly) finds every {@link TenantBillingAccount} whose {@link
 * TenantBillingAccount#getCurrentPeriodEnd()} has passed and, for each:
 * <ul>
 *   <li>a FREE-plan account just rolls its period forward silently — nothing to bill;</li>
 *   <li>an account marked {@link TenantBillingAccount#isCancelAtPeriodEnd()} downgrades to FREE
 *       through {@link BillingPlanChangeService} (a real, audited plan change, not a bare field
 *       write) rather than generating one more invoice for a cycle the tenant asked not to renew
 *       into;</li>
 *   <li>everything else gets a real subscription invoice generated for the cycle that just ended,
 *       then rolls into a fresh cycle.</li>
 * </ul>
 *
 * <p>Disabled by default — the same reasoning as {@code CampaignDispatcher}/{@code
 * KnowledgeBaseResyncScheduler}: this generates real Razorpay invoices against a live gateway, a
 * cost- and correctness-sensitive automatic action that should not run without an operator
 * explicitly opting in, especially before a real pilot partner exists to renew.
 *
 * <p>One failure does not sink the whole sweep: each account is processed and committed in its own
 * transaction ({@link #renewOne}), so a problem with one tenant's invoice generation (already
 * handled internally as a FAILED invoice row, not an exception — but defensively caught here too)
 * never blocks every other tenant's renewal in the same sweep.
 */
@Component
@ConditionalOnProperty(prefix = "agent.billing.renewal", name = "enabled", havingValue = "true")
public class BillingRenewalJob {

    private static final Logger log = LoggerFactory.getLogger(BillingRenewalJob.class);

    private final TenantBillingAccountRepository accountRepository;
    private final BillingInvoiceService invoiceService;
    private final BillingPlanChangeService planChangeService;
    private final TenantOnboardingService tenantOnboardingService;

    public BillingRenewalJob(
            TenantBillingAccountRepository accountRepository,
            BillingInvoiceService invoiceService,
            BillingPlanChangeService planChangeService,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.accountRepository = accountRepository;
        this.invoiceService = invoiceService;
        this.planChangeService = planChangeService;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    @Scheduled(fixedDelayString = "${agent.billing.renewal.sweep-interval-ms:3600000}")
    public void sweep() {
        Instant now = Instant.now();
        List<TenantBillingAccount> due = accountRepository.findByCurrentPeriodEndBefore(now);
        for (TenantBillingAccount account : due) {
            try {
                renewOne(account.getTenantId(), now);
            } catch (RuntimeException ex) {
                log.warn("Billing renewal failed for tenant={}: {}", account.getTenantId(), ex.getMessage());
            }
        }
    }

    @Transactional
    void renewOne(String tenantId, Instant now) {
        TenantBillingAccount account = accountRepository.findByTenantId(tenantId).orElse(null);
        if (account == null || account.getCurrentPeriodEnd() == null || now.isBefore(account.getCurrentPeriodEnd())) {
            return; // already handled by a concurrent sweep, or the account changed since the query ran
        }

        if (account.isCancelAtPeriodEnd()) {
            TenantResponse tenant = tenantOnboardingService.get(tenantId);
            TenantBillingAccount downgraded = planChangeService.changePlan(
                    tenantId, BillingPlan.FREE, "Cancelled subscription reached end of paid cycle",
                    tenant.displayName(), tenant.ownerEmail());
            downgraded.clearScheduledCancellation();
            downgraded.startNewBillingPeriod(now);
            return;
        }

        if (account.getPlan() != BillingPlan.FREE) {
            invoiceService.generateSubscriptionInvoice(tenantId, account.getCurrentPeriodStart(), account.getCurrentPeriodEnd());
        }
        account.startNewBillingPeriod(now);
    }
}
