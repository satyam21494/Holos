package com.holos.billing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingPlanChangeRepository extends JpaRepository<BillingPlanChange, Long> {
    List<BillingPlanChange> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
