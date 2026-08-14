package com.bankvoiceagent.industry.insurance;

import java.util.Optional;

/** Claims system boundary: first notice of loss, and status on an existing claim. */
public interface ClaimsClient {

    Optional<PolicySummary> findPolicy(String tenantId, String customerReference);

    /** Files a first notice of loss; returns the claim reference. */
    String fileNotice(String tenantId, String policyId, String lossType, String description);

    Optional<ClaimStatus> claimStatus(String tenantId, String claimReference);

    String providerName();
}
