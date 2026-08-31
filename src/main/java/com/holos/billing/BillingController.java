package com.holos.billing;

import com.holos.security.AuthenticatedActor;
import com.holos.security.rbac.TenantAdminAuthorization;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant subscription billing — Razorpay, selected via {@code agent.provider.billing}, distinct
 * from {@code com.holos.provider.payment.PaymentPort} (which is for in-call customer bill-pay, not
 * platform subscription billing). Tenant-scoped the same way every other Stage 8 controller
 * already is, entitlement enforced centrally by {@code TenantContextInterceptor}.
 * {@code TENANT_ADMIN}-or-higher only -- see {@link TenantAdminAuthorization}.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/billing")
@PreAuthorize(TenantAdminAuthorization.EXPRESSION)
public class BillingController {

    private final BillingAccountService accountService;
    private final BillingInvoiceService invoiceService;
    private final BillingPlanChangeService planChangeService;
    private final BillingLimitService limitService;
    private final BillingPaymentEventService paymentEventService;
    private final TenantOnboardingService tenantOnboardingService;
    private final BillingPlanUpgradeService planUpgradeService;
    private final BillingProrationService prorationService;
    private final BillingRefundService refundService;
    private final BillingTimelineService timelineService;

    public BillingController(
            BillingAccountService accountService,
            BillingInvoiceService invoiceService,
            BillingPlanChangeService planChangeService,
            BillingLimitService limitService,
            BillingPaymentEventService paymentEventService,
            TenantOnboardingService tenantOnboardingService,
            BillingPlanUpgradeService planUpgradeService,
            BillingProrationService prorationService,
            BillingRefundService refundService,
            BillingTimelineService timelineService
    ) {
        this.accountService = accountService;
        this.invoiceService = invoiceService;
        this.planChangeService = planChangeService;
        this.limitService = limitService;
        this.paymentEventService = paymentEventService;
        this.tenantOnboardingService = tenantOnboardingService;
        this.planUpgradeService = planUpgradeService;
        this.prorationService = prorationService;
        this.refundService = refundService;
        this.timelineService = timelineService;
    }

    /** One merged, time-ordered view across plan changes, payments, invoices, overages, and
     * refunds -- see {@link BillingTimelineService}. */
    @GetMapping("/timeline")
    public List<BillingTimelineEntry> timeline(@PathVariable String tenantId) {
        return timelineService.timeline(tenantId);
    }

    /** Changing plan with no payment involved -- correct for FREE, or an admin override. Moving to
     * a cheaper plan mid-cycle here still earns real proration credit ({@link
     * BillingProrationService#calculateDowngradeCredit}) for the unused portion already paid, even
     * though this endpoint itself never charges anything; moving to a self-serve paid plan should
     * go through {@link #createPlanUpgradeOrder} instead so the tenant actually pays for it. */
    @PutMapping("/account")
    public TenantBillingAccountResponse selectPlan(
            @PathVariable String tenantId, @Valid @RequestBody SelectBillingPlanRequest request
    ) {
        TenantResponse tenant = tenantOnboardingService.get(tenantId);
        Optional<TenantBillingAccount> existing = accountService.find(tenantId);
        BillingProrationService.DowngradeCredit credit = existing
                .map(account -> prorationService.calculateDowngradeCredit(account, request.plan(), Instant.now()))
                .orElse(new BillingProrationService.DowngradeCredit(0));

        TenantBillingAccount account = planChangeService.changePlan(
                tenantId, request.plan(), "Selected from billing account", tenant.displayName(), tenant.ownerEmail());
        account.addCredit(credit.creditPaise());
        return TenantBillingAccountResponse.from(account);
    }

    /** Marks the account to downgrade to FREE once the current paid cycle ends, rather than
     * cutting the tenant off mid-cycle they already paid for -- {@code BillingRenewalJob} performs
     * the actual downgrade once {@link TenantBillingAccount#getCurrentPeriodEnd()} passes. */
    @PostMapping("/account/cancel")
    public TenantBillingAccountResponse cancelAtPeriodEnd(@PathVariable String tenantId) {
        TenantBillingAccount account = accountService.find(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No billing account for tenant: " + tenantId));
        account.scheduleCancellation();
        return TenantBillingAccountResponse.from(account);
    }

    @PostMapping("/account/cancel/undo")
    public TenantBillingAccountResponse undoCancelAtPeriodEnd(@PathVariable String tenantId) {
        TenantBillingAccount account = accountService.find(tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No billing account for tenant: " + tenantId));
        account.clearScheduledCancellation();
        return TenantBillingAccountResponse.from(account);
    }

    /** Step 1 of the paid upgrade path: create a real Razorpay order for {@code plan}'s rate-card
     * price. Does not change the tenant's plan yet — see {@link #verifyPlanUpgrade}. Distinct from
     * {@link #selectPlan}, which changes the plan immediately with no payment at all (correct for
     * FREE, or an admin override; not correct for a self-serve paid upgrade). */
    @PostMapping("/plan-upgrade/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanUpgradeOrderResponse createPlanUpgradeOrder(
            @PathVariable String tenantId, @Valid @RequestBody PlanUpgradeOrderRequest request
    ) {
        try {
            return planUpgradeService.createOrder(tenantId, request);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        } catch (CheckoutProviderNotConfiguredException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        } catch (RazorpayApiException exception) {
            HttpStatus status = switch (exception.getStatusCode()) {
                case 401 -> HttpStatus.UNAUTHORIZED;
                case 503 -> HttpStatus.SERVICE_UNAVAILABLE;
                default -> HttpStatus.INTERNAL_SERVER_ERROR;
            };
            throw new ResponseStatusException(status, exception.getMessage());
        }
    }

    /** Step 2: verify the signature Razorpay's checkout modal handed back and, only on a genuine
     * match, actually apply {@code plan} and record the payment. A mismatch returns 400 and leaves
     * the tenant's plan untouched — the same "don't act on an unverified client claim" rule {@link
     * CheckoutController#verifyPayment} already applies. */
    @PostMapping("/plan-upgrade/orders/verify")
    public ResponseEntity<PlanUpgradeResponse> verifyPlanUpgrade(
            @PathVariable String tenantId, @Valid @RequestBody VerifyPlanUpgradeRequest request
    ) {
        try {
            PlanUpgradeResponse response = planUpgradeService.verifyAndApply(tenantId, request);
            return response.verified() ? ResponseEntity.ok(response) : ResponseEntity.badRequest().body(response);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    @GetMapping("/account")
    public TenantBillingAccountResponse account(@PathVariable String tenantId) {
        return accountService.find(tenantId)
                .map(TenantBillingAccountResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No billing account for tenant: " + tenantId));
    }

    @PostMapping("/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public BillingInvoiceResponse generateInvoice(
            @PathVariable String tenantId, @Valid @RequestBody GenerateInvoiceRequest request
    ) {
        try {
            BillingInvoice invoice = invoiceService.generateInvoice(
                    tenantId, request.periodStart(), request.periodEnd(),
                    request.amountPaise(), request.currency(), request.description());
            return BillingInvoiceResponse.from(invoice);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    /** Same idea as {@link #generateInvoice}, except the amount is never a caller-supplied number —
     * see {@link BillingInvoiceService#generateSubscriptionInvoice}. Use this for an ordinary
     * monthly subscription charge; use {@code POST /invoices} directly for anything that genuinely
     * needs a custom amount (an ENTERPRISE quote, a credit, a correction). */
    @PostMapping("/invoices/subscription")
    @ResponseStatus(HttpStatus.CREATED)
    public BillingInvoiceResponse generateSubscriptionInvoice(
            @PathVariable String tenantId, @Valid @RequestBody GenerateSubscriptionInvoiceRequest request
    ) {
        try {
            BillingInvoice invoice = invoiceService.generateSubscriptionInvoice(
                    tenantId, request.periodStart(), request.periodEnd());
            return BillingInvoiceResponse.from(invoice);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @GetMapping("/invoices")
    public List<BillingInvoiceResponse> invoices(@PathVariable String tenantId) {
        return invoiceService.list(tenantId).stream().map(BillingInvoiceResponse::from).toList();
    }

    @PostMapping("/invoices/{invoiceId}/retry")
    public BillingInvoiceResponse retryInvoice(@PathVariable String tenantId, @PathVariable Long invoiceId) {
        try {
            return BillingInvoiceResponse.from(invoiceService.retry(tenantId, invoiceId));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    /** Refunds a real, previously-SUCCEEDED payment through Razorpay's own Refunds API -- see
     * {@link BillingRefundService}. Records a FAILED audit row (200, not an error) if Razorpay
     * itself rejects the refund attempt; only a genuine input problem (wrong payment id, an
     * invalid amount, a payment with no recorded amount) is a 4xx. */
    @PostMapping("/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    public BillingRefundResponse refundPayment(
            @PathVariable String tenantId, @Valid @RequestBody RefundPaymentRequest request, Authentication authentication
    ) {
        try {
            String requestedBy = AuthenticatedActor.resolve(authentication, "unknown");
            return BillingRefundResponse.from(refundService.refund(tenantId, request, requestedBy));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        } catch (CheckoutProviderNotConfiguredException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        }
    }

    @GetMapping("/refunds")
    public List<BillingRefundResponse> refunds(@PathVariable String tenantId) {
        return refundService.list(tenantId).stream().map(BillingRefundResponse::from).toList();
    }

    @GetMapping("/limits")
    public BillingLimitsResponse limits(@PathVariable String tenantId) {
        try {
            return limitService.evaluate(tenantId, Instant.now());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PostMapping("/limits/check")
    public BillingQuotaResponse checkLimit(
            @PathVariable String tenantId, @Valid @RequestBody BillingLimitCheckRequest request
    ) {
        try {
            return limitService.check(tenantId, request.metric(), request.quantity());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @GetMapping("/plan-history")
    public List<BillingPlanChangeResponse> planHistory(@PathVariable String tenantId) {
        return planChangeService.list(tenantId).stream().map(BillingPlanChangeResponse::from).toList();
    }

    @GetMapping("/payments")
    public List<BillingPaymentEventResponse> payments(@PathVariable String tenantId) {
        return paymentEventService.list(tenantId).stream().map(BillingPaymentEventResponse::from).toList();
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public BillingPaymentEventResponse recordPayment(
            @PathVariable String tenantId, @Valid @RequestBody BillingPaymentEventRequest request
    ) {
        try {
            return BillingPaymentEventResponse.from(paymentEventService.record(tenantId, request));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PostMapping("/payments/{paymentId}/retry")
    public BillingPaymentEventResponse retryPayment(@PathVariable String tenantId, @PathVariable Long paymentId) {
        try {
            return BillingPaymentEventResponse.from(paymentEventService.retry(tenantId, paymentId));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PostMapping("/payments/{paymentId}/resolve")
    public BillingPaymentEventResponse resolvePayment(@PathVariable String tenantId, @PathVariable Long paymentId) {
        try {
            return BillingPaymentEventResponse.from(paymentEventService.resolve(tenantId, paymentId));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @GetMapping("/overages")
    public List<BillingOverageResponse> overages(@PathVariable String tenantId) {
        return limitService.overages(tenantId).stream().map(BillingOverageResponse::from).toList();
    }

    @PostMapping("/overages/{overageId}/acknowledge")
    public BillingOverageResponse acknowledgeOverage(@PathVariable String tenantId, @PathVariable Long overageId) {
        try {
            return BillingOverageResponse.from(limitService.acknowledgeOverage(tenantId, overageId));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PostMapping("/overages/{overageId}/waive")
    public BillingOverageResponse waiveOverage(@PathVariable String tenantId, @PathVariable Long overageId) {
        try {
            return BillingOverageResponse.from(limitService.waiveOverage(tenantId, overageId));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @GetMapping("/reliability")
    public BillingReliabilityResponse reliability(@PathVariable String tenantId) {
        return BillingReliabilityResponse.from(limitService.reliability(tenantId));
    }

    @PutMapping("/reliability")
    public BillingReliabilityResponse updateReliability(
            @PathVariable String tenantId, @Valid @RequestBody BillingReliabilityRequest request
    ) {
        return BillingReliabilityResponse.from(limitService.updateReliability(tenantId, request));
    }
}
