package com.holos.signup;

import com.holos.apikey.ApiKeyService;
import com.holos.apikey.IssuedApiKey;
import com.holos.billing.BillingAccountService;
import com.holos.billing.BillingPlan;
import com.holos.billing.TenantBillingAccount;
import com.holos.billing.TenantBillingAccountResponse;
import com.holos.security.rbac.TenantRole;
import com.holos.security.rbac.TenantUserRoleAssignmentService;
import com.holos.tenant.TenantOnboardingRequest;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Onboards a tenant and everything it needs to start calling the API in the same request: the
 * tenant record itself, a first API key (the only self-serve auth path this codebase has — see
 * {@code ApiKey}'s javadoc), a {@link BillingPlan#FREE} billing account, and a
 * {@link TenantRole#TENANT_ADMIN} grant for {@code ownerEmail}. That last one closes a real
 * bootstrap gap: {@code TenantUserRoleController} is {@code TENANT_ADMIN}-or-higher gated by
 * design (an {@code AGENT_DESIGNER} must not be able to grant itself a role), and
 * {@link TenantUserRoleAssignmentService#resolveOrBootstrap} only ever runs for an SSO login —
 * a tenant that never configures SSO (the default; see {@code AgentProperties.Security.Sso}) had
 * no path for {@code ownerEmail} to ever hold any role at all once assigned via a JWT bearer
 * token instead. Granting it here mirrors that same "first person becomes admin" bootstrap
 * pattern, just triggered by signup instead of a first SSO login.
 *
 * <p>A real signup form (email verification, password, captcha, rate limiting) is explicitly out
 * of scope for this slice, the same "not yet wired" honesty this codebase already applies
 * elsewhere: this endpoint proves the tenant-creation-to-first-API-call path end to end, not a
 * production-hardened public registration flow.
 */
@Service
public class SignupService {

    private final TenantOnboardingService tenantOnboardingService;
    private final ApiKeyService apiKeyService;
    private final BillingAccountService billingAccountService;
    private final TenantUserRoleAssignmentService tenantUserRoleAssignmentService;

    public SignupService(
            TenantOnboardingService tenantOnboardingService,
            ApiKeyService apiKeyService,
            BillingAccountService billingAccountService,
            TenantUserRoleAssignmentService tenantUserRoleAssignmentService
    ) {
        this.tenantOnboardingService = tenantOnboardingService;
        this.apiKeyService = apiKeyService;
        this.billingAccountService = billingAccountService;
        this.tenantUserRoleAssignmentService = tenantUserRoleAssignmentService;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        TenantResponse tenant = tenantOnboardingService.onboard(new TenantOnboardingRequest(
                request.tenantId(), request.displayName(), request.industry(), null, null, request.ownerEmail(),
                request.persona(), request.expectedMonthlyCallVolume()));

        IssuedApiKey issuedApiKey = apiKeyService.issue(tenant.tenantId(), "Signup key");

        TenantBillingAccount billingAccount = billingAccountService.ensureAccount(
                tenant.tenantId(), BillingPlan.FREE, tenant.displayName(), tenant.ownerEmail());

        tenantUserRoleAssignmentService.assign(tenant.tenantId(), tenant.ownerEmail(), TenantRole.TENANT_ADMIN);

        return new SignupResponse(tenant, issuedApiKey.apiKey(), TenantBillingAccountResponse.from(billingAccount));
    }
}
