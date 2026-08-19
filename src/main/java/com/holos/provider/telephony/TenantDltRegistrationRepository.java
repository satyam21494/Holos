package com.holos.provider.telephony;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantDltRegistrationRepository extends JpaRepository<TenantDltRegistration, Long> {

    Optional<TenantDltRegistration> findByTenantId(String tenantId);
}
