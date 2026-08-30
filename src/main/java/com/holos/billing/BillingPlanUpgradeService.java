package com.holos.billing;

import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import com.holos.voice.TelephonySignatureValidator;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wires a real Razorpay Standard Checkout payment to an actual plan change — the exact gap {@link
 * CheckoutController}'s own javadoc names and leaves open ("wiring a verified payment into a real
 * business record ... depends on what that payment is actually for ... real, separate follow-up
 * work"). This is that follow-up, scoped to exactly one use case: a tenant paying to move onto a
 * new {@link BillingPlan}. Reuses the same order-create/signature-verify primitives {@link
 * CheckoutService} already uses, against the one already-existing per-plan price card ({@link
 * BillingPlanPolicy#monthlyAmountPaise}) — no separate pricing invented here.
 *
 * <p>Deliberately two calls, not one: {@link #createOrder} never touches the tenant's plan or
 * billing account, only Razorpay's order API. The plan only actually changes in {@link
 * #verifyAndApply}, and only once a real signature match proves the browser's checkout modal
 * really completed — the same "don't act on an unverified client claim" discipline {@link
 * CheckoutController#verifyPayment} already applies, carried one step further into an actual
 * business-state change instead of stopping at a boolean.
 */
@Service
public class BillingPlanUpgradeService {

    private final RazorpayGatewayPort gateway;
    private final RazorpayProperties razorpayProperties;
    private final TelephonySignatureValidator signatureValidator;
    private final BillingAccountService accountService;
    private final BillingPlanChangeService planChangeService;
    private final BillingPaymentEventService paymentEventService;
    private final BillingPaymentEventRepository paymentEventRepository;
    private final TenantOnboardingService tenantOnboardingService;

    public BillingPlanUpgradeService(
            RazorpayGatewayPort gateway,
            RazorpayProperties razorpayProperties,
            TelephonySignatureValidator signatureValidator,
            BillingAccountService accountService,
            BillingPlanChangeService planChangeService,
            BillingPaymentEventService paymentEventService,
            BillingPaymentEventRepository paymentEventRepository,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.gateway = gateway;
        this.razorpayProperties = razorpayProperties;
        this.signatureValidator = signatureValidator;
        this.accountService = accountService;
        this.planChangeService = planChangeService;
        this.paymentEventService = paymentEventService;
        this.paymentEventRepository = paymentEventRepository;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    /** Creates a real Razorpay order for one month of {@code plan} at the rate-card price. FREE
     * and ENTERPRISE both price at zero paise ({@link BillingPlanPolicy}) — neither is a real
     * checkout: FREE needs no payment ({@code PUT /billing/account} already handles it directly),
     * and ENTERPRISE is a custom quote, not self-serve. Both are rejected here rather than handed
     * to Razorpay as a zero-amount order, which its own API would refuse anyway but with a far
     * less clear error. */
    public PlanUpgradeOrderResponse createOrder(String tenantId, BillingPlan plan) {
        accountService.find(tenantId)
                .orElseThrow(() -> new EntityNotFoundException("No billing account for tenant: " + tenantId));
        long amountPaise = BillingPlanPolicy.monthlyAmountPaise(plan);
        if (amountPaise <= 0) {
            throw new IllegalArgumentException(
                    "Plan " + plan + " has no self-serve checkout price — select it directly via "
                            + "PUT /billing/account (FREE) or contact sales for a custom quote (ENTERPRISE).");
        }
        String receipt = "plan-upgrade-" + tenantId + "-" + plan;
        RazorpayOrderResult order = gateway.createOrder(amountPaise, "INR", receipt);
        if (order.orderId() == null) {
            // Same reasoning as CheckoutService#createOrder: under the mock gateway there is no
            // real order for a checkout modal to open against, and that should fail loudly here
            // rather than hand the browser a null order_id.
            throw new CheckoutProviderNotConfiguredException();
        }
        return new PlanUpgradeOrderResponse(order.orderId(), order.amountPaise(), order.currency(),
                razorpayProperties.getKeyId(), plan);
    }

    /** Verifies the signature Razorpay's checkout modal handed back and, only on a genuine match,
     * actually changes the tenant's plan and records the payment. A mismatch changes nothing about
     * the tenant's billing account — it only records a FAILED payment event for the audit trail,
     * the same way a rejected {@code payment.failed} webhook does elsewhere in this package.
     * {@code razorpayPaymentId} is checked for prior use first so a retried/duplicated client call
     * can't apply the same payment twice. */
    @Transactional
    public PlanUpgradeResponse verifyAndApply(String tenantId, VerifyPlanUpgradeRequest request) {
        paymentEventRepository.findByTenantIdAndProviderPaymentId(tenantId, request.razorpayPaymentId())
                .ifPresent(existing -> {
                    throw new IllegalStateException(
                            "Payment " + request.razorpayPaymentId() + " was already processed for tenant " + tenantId);
                });

        boolean verified = signatureValidator.isValidRazorpayPaymentSignature(
                request.razorpayOrderId(), request.razorpayPaymentId(), request.razorpaySignature(),
                razorpayProperties.getKeySecret());

        if (!verified) {
            BillingPaymentEvent failed = paymentEventService.record(tenantId, new BillingPaymentEventRequest(
                    null, "RAZORPAY", request.razorpayPaymentId(), BillingPaymentStatus.FAILED,
                    "SIGNATURE_MISMATCH",
                    "Razorpay checkout signature did not verify for order " + request.razorpayOrderId()));
            return new PlanUpgradeResponse(false, null, BillingPaymentEventResponse.from(failed));
        }

        TenantResponse tenant = tenantOnboardingService.get(tenantId);
        TenantBillingAccount account = planChangeService.changePlan(
                tenantId, request.plan(),
                "Paid upgrade via Razorpay checkout (payment " + request.razorpayPaymentId() + ")",
                tenant.displayName(), tenant.ownerEmail());
        BillingPaymentEvent succeeded = paymentEventService.record(tenantId, new BillingPaymentEventRequest(
                null, "RAZORPAY", request.razorpayPaymentId(), BillingPaymentStatus.SUCCEEDED, null, null));

        return new PlanUpgradeResponse(true, TenantBillingAccountResponse.from(account),
                BillingPaymentEventResponse.from(succeeded));
    }
}
