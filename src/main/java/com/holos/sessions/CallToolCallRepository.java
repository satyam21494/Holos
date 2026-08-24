package com.holos.sessions;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CallToolCallRepository extends JpaRepository<CallToolCallRecord, Long> {

    boolean existsByToolCallId(String toolCallId);

    List<CallToolCallRecord> findBySessionIdOrderByStartedAtAsc(String sessionId);
}
