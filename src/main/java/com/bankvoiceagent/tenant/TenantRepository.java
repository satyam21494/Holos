package com.bankvoiceagent.tenant;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<TenantRecord, Long> {

    Optional<TenantRecord> findByTenantId(String tenantId);

    boolean existsByTenantId(String tenantId);

    List<TenantRecord> findAllByOrderByCreatedAtDesc();
}
