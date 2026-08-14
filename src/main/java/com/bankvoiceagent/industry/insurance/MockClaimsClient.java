package com.bankvoiceagent.industry.insurance;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default claims adapter. A customer reference containing "lapsed" has an inactive policy, so the
 * lapsed-cover branch can be exercised.
 */
@Component
@ConditionalOnProperty(name = "agent.insurance.provider", havingValue = "mock", matchIfMissing = true)
public class MockClaimsClient implements ClaimsClient {

    private final Map<String, ClaimStatus> claims = new ConcurrentHashMap<>();

    @Override
    public Optional<PolicySummary> findPolicy(String tenantId, String customerReference) {
        if (customerReference == null || customerReference.isBlank()) {
            return Optional.empty();
        }
        boolean lapsed = customerReference.toLowerCase(Locale.ROOT).contains("lapsed");
        return Optional.of(new PolicySummary(
                "pol_" + Math.abs(customerReference.hashCode()),
                "****" + suffix(customerReference),
                "Comprehensive Motor",
                !lapsed,
                lapsed ? LocalDate.now().minusMonths(2) : LocalDate.now().plusMonths(9)
        ));
    }

    @Override
    public String fileNotice(String tenantId, String policyId, String lossType, String description) {
        String reference = "clm_" + UUID.randomUUID();
        claims.put(key(tenantId, reference), new ClaimStatus(reference, "RECEIVED", false, LocalDate.now()));
        return reference;
    }

    @Override
    public Optional<ClaimStatus> claimStatus(String tenantId, String claimReference) {
        return Optional.ofNullable(claims.get(key(tenantId, claimReference)));
    }

    @Override
    public String providerName() {
        return "mock";
    }

    private String key(String tenantId, String value) {
        return tenantId + "|" + value;
    }

    private String suffix(String value) {
        String digits = value.replaceAll("\\D", "");
        return digits.length() >= 4 ? digits.substring(digits.length() - 4) : "0000";
    }
}
