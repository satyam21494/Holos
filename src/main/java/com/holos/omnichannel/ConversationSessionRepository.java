package com.holos.omnichannel;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationSessionRepository extends JpaRepository<ConversationSession, Long> {

    Optional<ConversationSession> findByIdAndTenantId(Long id, String tenantId);

    Optional<ConversationSession> findByTenantIdAndExternalSessionId(String tenantId, String externalSessionId);

    List<ConversationSession> findByTenantIdOrderByLastActivityAtDesc(String tenantId);
}
