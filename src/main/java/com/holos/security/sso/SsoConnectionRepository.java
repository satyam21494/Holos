package com.holos.security.sso;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SsoConnectionRepository extends JpaRepository<SsoConnection, Long> {

    Optional<SsoConnection> findByTenantId(String tenantId);

    Optional<SsoConnection> findByTenantIdAndEnabledTrue(String tenantId);
}
