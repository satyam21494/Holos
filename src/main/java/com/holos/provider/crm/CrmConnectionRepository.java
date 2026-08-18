package com.holos.provider.crm;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CrmConnectionRepository extends JpaRepository<CrmConnection, Long> {

    Optional<CrmConnection> findByTenantId(String tenantId);

    Optional<CrmConnection> findByTenantIdAndEnabledTrue(String tenantId);
}
