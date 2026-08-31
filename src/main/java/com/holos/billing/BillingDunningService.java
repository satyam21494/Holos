package com.holos.billing;

import com.holos.observability.OperationalMetrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * G3 (docs/production-launch-roadmap.md): the escalation/recovery policy that was entirely
 * missing before this. {@link BillingPaymentEvent} already modeled {@code FAILED}/{@code RETRYING}/
 * {@code RESOLVED} with a {@code nextRetryAt}, and {@link BillingReliability} already modeled
 * {@code DEGRADED}/{@code READ_ONLY}/{@code SUSPENDED} gating usage in {@link BillingLimitService} --
 * but nothing anywhere ever drove either automatically from a real payment failure. The only path
 * that ever touched them was a human manually calling the admin API
 * ({@code BillingPaymentEventService.record}/{@code BillingLimitService.updateReliability}).
 * {@link RazorpayWebhookService} now calls into this class from real {@code payment.failed}/
 * {@code invoice.expired} webhooks, closing that gap.
 *
 * <p><b>Escalation policy</b> (deliberately simple, tied directly to {@link
 * BillingPaymentEvent#getAttemptCount()} rather than a separately-tracked counter): the first
 * failure on an invoice degrades the tenant (a warning state, usage still allowed -- see {@code
 * BillingLimitService.evaluate}'s {@code allowed} check); a second or third failure on the same
 * invoice cuts usage off ({@code READ_ONLY}); a fourth or later suspends the account outright.
 * Escalation only ever moves toward more severe -- a lower-severity computed target never
 * downgrades a reliability state a human or an earlier failure already pushed further (guarded by
 * {@link BillingReliabilityState#ordinal()}, since the enum is declared in severity order).
 *
 * <p><b>Recovery</b>: a later {@code invoice.paid} for the SAME invoice resolves that invoice's
 * outstanding event; once a tenant has zero unresolved events left across every invoice,
 * reliability returns to {@code HEALTHY} and a suspended account is reactivated. Recovery does
 * NOT distinguish "this invoice got paid" from "an admin manually resolved the underlying event" --
 * both look identical once {@link BillingPaymentEvent#resolve()} has been called, which is the
 * correct behavior: either one means the failure this service escalated over is no longer real.
 *
 * <p><b>Known limitation, not silently papered over</b>: recovery also can't distinguish "this
 * tenant's reliability state was set by dunning" from "an admin set it via the {@code
 * updateReliability} admin API for an unrelated reason" (fraud, a manual compliance hold) --
 * {@link BillingReliability} carries one state, not a source. A tenant an admin suspended for a
 * non-payment reason would get silently reactivated here if that same tenant happens to have zero
 * outstanding payment failures when a later invoice.paid arrives. Fixing this needs a tracked
 * suspension source, which is a real, separate schema change, not attempted here.
 *
 * <p><b>What this deliberately does not do</b>: attempt to re-charge the customer. Razorpay's
 * {@code RazorpayGatewayPort} has no "retry this invoice" operation to call -- the invoice's own
 * {@code short_url} stays open for the customer to pay themselves until Razorpay's own {@code
 * invoice.expired} fires, which is the real, unambiguous "this will not be paid on its own" signal
 * this service keys off. Nor does it send the tenant a reminder -- there is no email/SMTP
 * integration anywhere in this codebase (see docs/production-launch-roadmap.md's Part 3) to send
 * one through; {@code BillingPaymentEvent.getNextRetryAt()} stays populated for an operator to see
 * in an admin view, not as a trigger this service itself schedules against.
 */
@Service
public class BillingDunningService {

    private final BillingPaymentEventRepository paymentEventRepository;
    private final BillingReliabilityRepository reliabilityRepository;
    private final BillingAccountService accountService;
    private final OperationalMetrics operationalMetrics;

    public BillingDunningService(
            BillingPaymentEventRepository paymentEventRepository,
            BillingReliabilityRepository reliabilityRepository,
            BillingAccountService accountService,
            OperationalMetrics operationalMetrics
    ) {
        this.paymentEventRepository = paymentEventRepository;
        this.reliabilityRepository = reliabilityRepository;
        this.accountService = accountService;
        this.operationalMetrics = operationalMetrics;
    }

    /** Idempotent against Razorpay's own webhook redelivery (Razorpay retries on any non-2xx, and
     * can deliver more than once even on success): a redelivered {@code payment.failed}/{@code
     * invoice.expired} for the exact same {@code providerPaymentId} as the invoice's current
     * unresolved event is the SAME failed attempt being reported twice, not a second real failure
     * -- it's recognized and skipped rather than calling {@link BillingPaymentEvent#retry()} again,
     * which would otherwise double-escalate a tenant toward suspension for one real failure. A
     * genuinely different {@code providerPaymentId} (the customer tried paying again and failed
     * again) still counts as a real new attempt. {@code null} {@code providerPaymentId} (the {@code
     * invoice.expired} case, which has no payment behind it) is never treated as a duplicate of a
     * prior null-id failure, since two such events could be two genuinely different terminal
     * signals. */
    @Transactional
    public void recordFailure(BillingInvoice invoice, String providerPaymentId, String failureCode, String failureMessage) {
        var existingEvent = paymentEventRepository.findFirstByInvoiceIdAndResolvedAtIsNull(invoice.getId());
        if (existingEvent.isPresent() && providerPaymentId != null
                && providerPaymentId.equals(existingEvent.get().getProviderPaymentId())) {
            return;
        }
        BillingPaymentEvent event = existingEvent
                .map(existing -> {
                    existing.retry();
                    return existing;
                })
                .orElseGet(() -> new BillingPaymentEvent(
                        invoice.getTenantId(), invoice.getId(), "razorpay", providerPaymentId,
                        BillingPaymentStatus.FAILED, failureCode, failureMessage));
        paymentEventRepository.save(event);
        operationalMetrics.recordBillingPaymentFailure(invoice.getTenantId(), "razorpay");
        escalate(invoice.getTenantId(), event.getAttemptCount());
    }

    @Transactional
    public void recordSuccess(BillingInvoice invoice) {
        paymentEventRepository.findFirstByInvoiceIdAndResolvedAtIsNull(invoice.getId())
                .ifPresent(event -> {
                    event.resolve();
                    paymentEventRepository.save(event);
                });
        if (!paymentEventRepository.existsByTenantIdAndResolvedAtIsNull(invoice.getTenantId())) {
            recover(invoice.getTenantId());
        }
    }

    private void escalate(String tenantId, int attemptCount) {
        BillingReliabilityState target = escalationFor(attemptCount);
        BillingReliability reliability = reliabilityRepository.findByTenantId(tenantId)
                .orElseGet(() -> new BillingReliability(tenantId));
        if (target.ordinal() > reliability.getState().ordinal()) {
            reliability.update(target, "Payment failure attempt #" + attemptCount, null);
            reliabilityRepository.save(reliability);
        }
        if (target == BillingReliabilityState.SUSPENDED) {
            accountService.suspend(tenantId);
        }
    }

    private void recover(String tenantId) {
        reliabilityRepository.findByTenantId(tenantId).ifPresent(reliability -> {
            reliability.update(BillingReliabilityState.HEALTHY, "All outstanding payment failures resolved", null);
            reliabilityRepository.save(reliability);
        });
        accountService.reactivate(tenantId);
    }

    private static BillingReliabilityState escalationFor(int attemptCount) {
        if (attemptCount >= 4) {
            return BillingReliabilityState.SUSPENDED;
        }
        if (attemptCount >= 2) {
            return BillingReliabilityState.READ_ONLY;
        }
        return BillingReliabilityState.DEGRADED;
    }
}
