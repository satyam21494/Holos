package com.holos.billing;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingReliabilityRepository extends JpaRepository<BillingReliability, Long> {
    Optional<BillingReliability> findByTenantId(String tenantId);
}
