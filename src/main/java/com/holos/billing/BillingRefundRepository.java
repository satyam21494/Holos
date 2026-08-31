package com.holos.billing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingRefundRepository extends JpaRepository<BillingRefund, Long> {
    List<BillingRefund> findByTenantIdOrderByOccurredAtDesc(String tenantId);
}
