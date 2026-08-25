package com.holos.provider.plivo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlivoPortInOrderRepository extends JpaRepository<PlivoPortInOrder, Long> {
    List<PlivoPortInOrder> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<PlivoPortInOrder> findByIdAndTenantId(Long id, String tenantId);
}
