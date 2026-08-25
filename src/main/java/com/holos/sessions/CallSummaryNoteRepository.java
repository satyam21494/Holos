package com.holos.sessions;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CallSummaryNoteRepository extends JpaRepository<CallSummaryNote, String> {
    List<CallSummaryNote> findByTenantIdAndSessionIdOrderByUpdatedAtDesc(String tenantId, String sessionId);
    Optional<CallSummaryNote> findFirstByTenantIdAndSessionIdAndSourceOrderByUpdatedAtDesc(String tenantId, String sessionId, CallSummarySource source);
}
