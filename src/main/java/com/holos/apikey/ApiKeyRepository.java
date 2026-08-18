package com.holos.apikey;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    Optional<ApiKey> findByHashedKeyAndRevokedAtIsNull(String hashedKey);

    List<ApiKey> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    /** Scoped by both id and tenant, so a caller can never revoke another tenant's key by guessing an id. */
    Optional<ApiKey> findByIdAndTenantId(Long id, String tenantId);
}
