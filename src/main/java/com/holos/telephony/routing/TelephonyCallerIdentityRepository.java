package com.holos.telephony.routing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelephonyCallerIdentityRepository extends JpaRepository<TelephonyCallerIdentity, Long> {
    List<TelephonyCallerIdentity> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<TelephonyCallerIdentity> findByTenantIdAndIdentityId(String tenantId, String identityId);
}
