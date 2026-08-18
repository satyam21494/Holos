package com.holos.signup;

import com.holos.apikey.ApiKeyService;
import com.holos.apikey.IssuedApiKey;
import com.holos.billing.BillingAccountService;
import com.holos.billing.BillingPlan;
import com.holos.billing.TenantBillingAccount;
import com.holos.billing.TenantBillingAccountResponse;
import com.holos.tenant.TenantOnboardingRequest;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Onboards a tenant and everything it needs to start calling the API in the same request: the
 * tenant record itself, a first API key (the only self-serve auth path this codebase has — see
 * {@code ApiKey}'s javadoc), and a {@link BillingPlan#FREE} billing account. A real signup form
 * (email verification, password, captcha, rate limiting) is explicitly out of scope for this
 * slice, the same "not yet wired" honesty this codebase already applies elsewhere: this endpoint
 * proves the tenant-creation-to-first-API-call path end to end, not a production-hardened public
 * registration flow.
 */
@Service
public class SignupService {

    private final TenantOnboardingService tenantOnboardingService;
    private final ApiKeyService apiKeyService;
    private final BillingAccountService billingAccountService;

    public SignupService(
            TenantOnboardingService tenantOnboardingService,
            ApiKeyService apiKeyService,
            BillingAccountService billingAccountService
    ) {
        this.tenantOnboardingService = tenantOnboardingService;
        this.apiKeyService = apiKeyService;
        this.billingAccountService = billingAccountService;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        TenantResponse tenant = tenantOnboardingService.onboard(new TenantOnboardingRequest(
                request.tenantId(), request.displayName(), request.industry(), null, null, request.ownerEmail()));

        IssuedApiKey issuedApiKey = apiKeyService.issue(tenant.tenantId(), "Signup key");

        TenantBillingAccount billingAccount = billingAccountService.ensureAccount(
                tenant.tenantId(), BillingPlan.FREE, tenant.displayName(), tenant.ownerEmail());

        return new SignupResponse(tenant, issuedApiKey.apiKey(), TenantBillingAccountResponse.from(billingAccount));
    }
}
