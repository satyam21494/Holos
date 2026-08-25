package com.holos.provider.plivo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlivoManagedNumberRepository extends JpaRepository<PlivoManagedNumber, Long> {
    List<PlivoManagedNumber> findByTenantIdOrderByProvisionedAtDesc(String tenantId);
    Optional<PlivoManagedNumber> findByIdAndTenantId(Long id, String tenantId);
}
