package com.bankvoiceagent.industry.consumer;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsumerServiceRequestRepository extends JpaRepository<ConsumerServiceRequestRecord, Long> {

    Optional<ConsumerServiceRequestRecord> findByRequestIdAndTenantId(String requestId, String tenantId);

    List<ConsumerServiceRequestRecord> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
