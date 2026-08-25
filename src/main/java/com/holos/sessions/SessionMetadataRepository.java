package com.holos.sessions;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionMetadataRepository extends JpaRepository<SessionMetadata, Long> {
    Optional<SessionMetadata> findByTenantIdAndSessionId(String tenantId, String sessionId);
}
