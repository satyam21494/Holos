package com.holos.signup;

import com.holos.billing.TenantBillingAccountResponse;
import com.holos.tenant.TenantResponse;

/**
 * The one response that ever carries the plaintext API key — see {@code ApiKeyService.issue}'s
 * javadoc for why it is never stored or returned again after this.
 */
public record SignupResponse(
        TenantResponse tenant,
        String apiKey,
        TenantBillingAccountResponse billingAccount
) {
}
