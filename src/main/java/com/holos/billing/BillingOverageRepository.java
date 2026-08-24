package com.holos.billing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingOverageRepository extends JpaRepository<BillingOverage, Long> {
    List<BillingOverage> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<BillingOverage> findByTenantIdAndPeriodStartAndMetricAndStatus(
            String tenantId, Instant periodStart, BillingLimitMetric metric, BillingOverageStatus status);
    Optional<BillingOverage> findByIdAndTenantId(Long id, String tenantId);
}
