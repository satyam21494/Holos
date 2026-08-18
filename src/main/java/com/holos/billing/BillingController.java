package com.holos.billing;

import com.holos.security.rbac.TenantAdminAuthorization;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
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
    private final TenantOnboardingService tenantOnboardingService;

    public BillingController(
            BillingAccountService accountService,
            BillingInvoiceService invoiceService,
            TenantOnboardingService tenantOnboardingService
    ) {
        this.accountService = accountService;
        this.invoiceService = invoiceService;
        this.tenantOnboardingService = tenantOnboardingService;
    }

    @PutMapping("/account")
    public TenantBillingAccountResponse selectPlan(
            @PathVariable String tenantId, @Valid @RequestBody SelectBillingPlanRequest request
    ) {
        TenantResponse tenant = tenantOnboardingService.get(tenantId);
        TenantBillingAccount account = accountService.ensureAccount(
                tenantId, request.plan(), tenant.displayName(), tenant.ownerEmail());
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
}
