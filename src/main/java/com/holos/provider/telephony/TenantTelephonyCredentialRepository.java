package com.holos.provider.telephony;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantTelephonyCredentialRepository extends JpaRepository<TenantTelephonyCredential, Long> {

    Optional<TenantTelephonyCredential> findByTenantIdAndProvider(String tenantId, TelephonyCredentialProvider provider);

    Optional<TenantTelephonyCredential> findByTenantIdAndProviderAndEnabledTrue(
            String tenantId, TelephonyCredentialProvider provider);

    List<TenantTelephonyCredential> findByTenantIdOrderByCreatedAtAsc(String tenantId);
}
