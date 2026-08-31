package com.holos.billing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantBillingAccountRepository extends JpaRepository<TenantBillingAccount, Long> {

    Optional<TenantBillingAccount> findByTenantId(String tenantId);

    /** The sweep {@link BillingRenewalJob} runs against -- every account whose billing cycle has
     * actually ended (a null {@code currentPeriodEnd} never matches, so an account created before
     * that field existed is simply never picked up rather than crashing the sweep). */
    List<TenantBillingAccount> findByCurrentPeriodEndBefore(Instant now);
}
