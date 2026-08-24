package com.holos.omnichannel;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, Long> {

    List<ConversationMessage> findByConversationIdOrderBySequenceNumberAsc(Long conversationId);

    int countByConversationId(Long conversationId);

    long countByTenantIdAndOccurredAtBetween(String tenantId, Instant from, Instant to);
}
