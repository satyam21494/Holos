package com.holos.tenant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lets a tenant read their own workspace record.
 *
 * <p>Closes a gap found while building the operations console: the only tenant lookup was
 * {@code GET /api/v1/platform/tenants/{tenantId}}, which is restricted to platform roles
 * ({@code PLATFORM_ADMIN}/{@code ADMIN}/{@code OPERATOR}/{@code SERVICE}) — so a
 * {@code TENANT_ADMIN} could read their own agents, calls, invoices and knowledge bases, but not
 * the workspace record those all belong to. The operations console needs the industry from it to
 * know which of the nine per-industry request endpoints applies.
 *
 * <p>Deliberately read-only and deliberately separate from {@code TenantPlatformController}: that
 * one is the platform operator's view across every tenant and must stay platform-gated. This is
 * the tenant's view of themselves, and like every other {@code /api/v1/tenants/{tenantId}/**}
 * route it passes through {@code TenantContextInterceptor}, which already refuses a principal that
 * is not entitled to the tenant in the path.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}")
public class TenantProfileController {

    private final TenantOnboardingService tenantOnboardingService;

    public TenantProfileController(TenantOnboardingService tenantOnboardingService) {
        this.tenantOnboardingService = tenantOnboardingService;
    }

    @GetMapping("/profile")
    public TenantResponse profile(@PathVariable String tenantId) {
        return tenantOnboardingService.get(tenantId);
    }
}
