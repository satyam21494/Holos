package com.holos.billing;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingQuotaSnapshotRepository extends JpaRepository<BillingQuotaSnapshot, Long> {
    Optional<BillingQuotaSnapshot> findByTenantIdAndPeriodStart(String tenantId, Instant periodStart);
}
