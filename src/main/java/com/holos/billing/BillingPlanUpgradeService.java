package com.holos.billing;

import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import com.holos.voice.TelephonySignatureValidator;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wires a real Razorpay Standard Checkout payment to an actual plan change — the exact gap {@link
 * CheckoutController}'s own javadoc names and leaves open ("wiring a verified payment into a real
 * business record ... depends on what that payment is actually for ... real, separate follow-up
 * work"). Charges the already-existing per-plan rate card ({@link
 * BillingPlanPolicy#monthlyAmountPaise}), prorated against the tenant's active billing cycle by
 * {@link BillingProrationService} and taxed by {@link BillingTaxPolicy} — not a flat re-charge of
 * the new plan's full price on top of what a mid-cycle tenant already paid.
 *
 * <p>Deliberately two calls, not one: {@link #createOrder} never touches the tenant's plan or
 * billing account for a real-money upgrade — only once {@link #verifyAndApply} confirms a genuine
 * signature match against the exact {@link BillingCheckoutOrder} {@code createOrder} recorded does
 * the plan actually change. The one exception is an upgrade fully covered by existing account
 * credit: there is no real payment to verify in that case, so {@code createOrder} applies it
 * immediately — see its own javadoc.
 */
@Service
public class BillingPlanUpgradeService {

    private final RazorpayGatewayPort gateway;
    private final RazorpayProperties razorpayProperties;
    private final TelephonySignatureValidator signatureValidator;
    private final TenantBillingAccountRepository accountRepository;
    private final BillingPlanChangeService planChangeService;
    private final BillingPaymentEventService paymentEventService;
    private final BillingPaymentEventRepository paymentEventRepository;
    private final BillingCheckoutOrderRepository checkoutOrderRepository;
    private final BillingProrationService prorationService;
    private final TenantOnboardingService tenantOnboardingService;

    public BillingPlanUpgradeService(
            RazorpayGatewayPort gateway,
            RazorpayProperties razorpayProperties,
            TelephonySignatureValidator signatureValidator,
            TenantBillingAccountRepository accountRepository,
            BillingPlanChangeService planChangeService,
            BillingPaymentEventService paymentEventService,
            BillingPaymentEventRepository paymentEventRepository,
            BillingCheckoutOrderRepository checkoutOrderRepository,
            BillingProrationService prorationService,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.gateway = gateway;
        this.razorpayProperties = razorpayProperties;
        this.signatureValidator = signatureValidator;
        this.accountRepository = accountRepository;
        this.planChangeService = planChangeService;
        this.paymentEventService = paymentEventService;
        this.paymentEventRepository = paymentEventRepository;
        this.checkoutOrderRepository = checkoutOrderRepository;
        this.prorationService = prorationService;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    /** Creates a real Razorpay order for the prorated, taxed cost of moving to {@code
     * request.plan()} — or, if the tenant's account credit fully covers it, applies the plan
     * change immediately with no Razorpay round-trip at all ({@code paymentRequired=false} in the
     * response; there is nothing for the caller to verify afterward). FREE and ENTERPRISE both
     * price at zero paise ({@link BillingPlanPolicy}) and are rejected outright: FREE needs no
     * payment ({@code PUT /billing/account} already handles it directly), and ENTERPRISE is a
     * custom quote, not self-serve. {@code request.idempotencyKey()}, when supplied, makes a
     * retried call return the exact same result instead of creating a second real order or
     * consuming credit twice. */
    @Transactional
    public PlanUpgradeOrderResponse createOrder(String tenantId, PlanUpgradeOrderRequest request) {
        BillingPlan plan = request.plan();
        String idempotencyKey = blankToNull(request.idempotencyKey());
        if (idempotencyKey != null) {
            Optional<BillingCheckoutOrder> existing =
                    checkoutOrderRepository.findByTenantIdAndIdempotencyKey(tenantId, idempotencyKey);
            if (existing.isPresent()) {
                return toResponse(existing.get());
            }
        }

        TenantBillingAccount account = accountRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No billing account for tenant: " + tenantId));
        if (BillingPlanPolicy.monthlyAmountPaise(plan) <= 0) {
            throw new IllegalArgumentException(
                    "Plan " + plan + " has no self-serve checkout price — select it directly via "
                            + "PUT /billing/account (FREE) or contact sales for a custom quote (ENTERPRISE).");
        }

        BillingProrationService.UpgradeCharge charge = prorationService.calculateUpgradeCharge(account, plan, Instant.now());
        if (charge.chargeBaseAmountPaise() <= 0) {
            String creditReference = "credit-" + tenantId + "-" + plan + "-" + Instant.now().toEpochMilli();
            applyUpgrade(tenantId, plan, "CREDIT_BALANCE", creditReference, charge.creditAppliedPaise());
            paymentEventService.record(tenantId, new BillingPaymentEventRequest(
                    null, "CREDIT_BALANCE", creditReference, 0L, BillingPaymentStatus.SUCCEEDED, null, null));
            BillingCheckoutOrder record = checkoutOrderRepository.save(new BillingCheckoutOrder(
                    tenantId, plan, idempotencyKey, null, false, 0, 0, charge.creditAppliedPaise(), "INR"));
            return toResponse(record);
        }

        long taxPaise = BillingTaxPolicy.taxPaise(charge.chargeBaseAmountPaise());
        long totalPaise = charge.chargeBaseAmountPaise() + taxPaise;
        String receipt = "plan-upgrade-" + tenantId + "-" + plan + "-" + Instant.now().toEpochMilli();
        RazorpayOrderResult order = gateway.createOrder(totalPaise, "INR", receipt);
        if (order.orderId() == null) {
            // Same reasoning as CheckoutService#createOrder: under the mock gateway there is no
            // real order for a checkout modal to open against, and that should fail loudly here
            // rather than hand the browser a null order_id.
            throw new CheckoutProviderNotConfiguredException();
        }

        BillingCheckoutOrder record = checkoutOrderRepository.save(new BillingCheckoutOrder(
                tenantId, plan, idempotencyKey, order.orderId(), true,
                charge.chargeBaseAmountPaise(), taxPaise, charge.creditAppliedPaise(), "INR"));
        return toResponse(record);
    }

    /** Verifies the signature Razorpay's checkout modal handed back and, only on a genuine match,
     * actually changes the tenant's plan and records the payment. A mismatch changes nothing about
     * the tenant's billing account — it only records a FAILED payment event for the audit trail.
     * The plan applied and the credit consumed are read back from the {@link BillingCheckoutOrder}
     * {@link #createOrder} recorded, not from the request — a client can't apply a different plan
     * than the one it actually paid for by lying about {@code request.plan()}. Both {@code
     * razorpayPaymentId} reuse and re-verifying an already-consumed order are rejected as already
     * processed. */
    @Transactional
    public PlanUpgradeResponse verifyAndApply(String tenantId, VerifyPlanUpgradeRequest request) {
        paymentEventRepository.findByTenantIdAndProviderPaymentId(tenantId, request.razorpayPaymentId())
                .ifPresent(existing -> {
                    throw new IllegalStateException(
                            "Payment " + request.razorpayPaymentId() + " was already processed for tenant " + tenantId);
                });
        BillingCheckoutOrder order = checkoutOrderRepository
                .findByTenantIdAndRazorpayOrderId(tenantId, request.razorpayOrderId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "No checkout order found for tenant " + tenantId + " and order " + request.razorpayOrderId()));
        if (order.getStatus() == BillingCheckoutOrderStatus.CONSUMED) {
            throw new IllegalStateException("Order " + request.razorpayOrderId() + " was already consumed");
        }
        if (order.getPlan() != request.plan()) {
            throw new IllegalArgumentException(
                    "Requested plan " + request.plan() + " does not match the plan order "
                            + request.razorpayOrderId() + " was created for (" + order.getPlan() + ")");
        }

        boolean verified = signatureValidator.isValidRazorpayPaymentSignature(
                request.razorpayOrderId(), request.razorpayPaymentId(), request.razorpaySignature(),
                razorpayProperties.getKeySecret());

        if (!verified) {
            BillingPaymentEvent failed = paymentEventService.record(tenantId, new BillingPaymentEventRequest(
                    null, "RAZORPAY", request.razorpayPaymentId(), null, BillingPaymentStatus.FAILED,
                    "SIGNATURE_MISMATCH",
                    "Razorpay checkout signature did not verify for order " + request.razorpayOrderId()));
            return new PlanUpgradeResponse(false, null, BillingPaymentEventResponse.from(failed));
        }

        order.markConsumed();
        TenantBillingAccount account = applyUpgrade(
                tenantId, order.getPlan(), "RAZORPAY", request.razorpayPaymentId(), order.getCreditAppliedPaise());
        BillingPaymentEvent succeeded = paymentEventService.record(tenantId, new BillingPaymentEventRequest(
                null, "RAZORPAY", request.razorpayPaymentId(), order.getTotalAmountPaise(),
                BillingPaymentStatus.SUCCEEDED, null, null));

        return new PlanUpgradeResponse(true, TenantBillingAccountResponse.from(account),
                BillingPaymentEventResponse.from(succeeded));
    }

    /** Common to both the real-payment and credit-only paths: change the plan, consume the
     * quoted credit, and start a fresh 30-day cycle from now — a real payment (or a fully-credited
     * equivalent) resets "when the next charge is due" to today, the same way any subscription
     * product treats a plan change as the start of a new cycle. */
    private TenantBillingAccount applyUpgrade(
            String tenantId, BillingPlan plan, String provider, String providerReference, long creditToConsume
    ) {
        TenantResponse tenant = tenantOnboardingService.get(tenantId);
        TenantBillingAccount account = planChangeService.changePlan(
                tenantId, plan,
                "Paid upgrade via " + provider + " (" + providerReference + ")",
                tenant.displayName(), tenant.ownerEmail());
        account.useCredit(creditToConsume);
        account.startNewBillingPeriod(Instant.now());
        return account;
    }

    private PlanUpgradeOrderResponse toResponse(BillingCheckoutOrder order) {
        return new PlanUpgradeOrderResponse(
                order.isRequiresPayment(), order.getRazorpayOrderId(), order.getBaseAmountPaise(),
                order.getTaxPaise(), order.getTotalAmountPaise(), order.getCurrency(),
                order.isRequiresPayment() ? razorpayProperties.getKeyId() : null, order.getPlan());
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
