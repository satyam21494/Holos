package com.holos.billing;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantBillingAccountRepository extends JpaRepository<TenantBillingAccount, Long> {

    Optional<TenantBillingAccount> findByTenantId(String tenantId);
}
