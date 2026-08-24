package com.holos.billing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingPaymentEventRepository extends JpaRepository<BillingPaymentEvent, Long> {
    List<BillingPaymentEvent> findByTenantIdOrderByOccurredAtDesc(String tenantId);
    Optional<BillingPaymentEvent> findByIdAndTenantId(Long id, String tenantId);
}
