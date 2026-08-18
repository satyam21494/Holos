package com.holos.billing;

import java.time.Instant;

public record TenantBillingAccountResponse(
        BillingPlan plan,
        String razorpayCustomerId,
        BillingAccountStatus status,
        Instant createdAt
) {

    public static TenantBillingAccountResponse from(TenantBillingAccount account) {
        return new TenantBillingAccountResponse(
                account.getPlan(), account.getRazorpayCustomerId(), account.getStatus(), account.getCreatedAt());
    }
}
