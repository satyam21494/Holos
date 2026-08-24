package com.holos.billing;

import com.holos.security.rbac.TenantAdminAuthorization;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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

    public BillingController(
            BillingAccountService accountService,
            BillingInvoiceService invoiceService,
            BillingPlanChangeService planChangeService,
            BillingLimitService limitService,
            BillingPaymentEventService paymentEventService,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.accountService = accountService;
        this.invoiceService = invoiceService;
        this.planChangeService = planChangeService;
        this.limitService = limitService;
        this.paymentEventService = paymentEventService;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    @PutMapping("/account")
    public TenantBillingAccountResponse selectPlan(
            @PathVariable String tenantId, @Valid @RequestBody SelectBillingPlanRequest request
    ) {
        TenantResponse tenant = tenantOnboardingService.get(tenantId);
        TenantBillingAccount account = planChangeService.changePlan(
                tenantId, request.plan(), "Selected from billing account", tenant.displayName(), tenant.ownerEmail());
        return TenantBillingAccountResponse.from(account);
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
