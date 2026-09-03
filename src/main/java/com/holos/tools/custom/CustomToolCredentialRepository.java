package com.holos.tools.custom;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomToolCredentialRepository extends JpaRepository<CustomToolCredential, Long> {
    List<CustomToolCredential> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<CustomToolCredential> findByTenantIdAndCredentialId(String tenantId, String credentialId);
}
