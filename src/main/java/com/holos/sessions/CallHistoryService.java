package com.holos.sessions;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.time.Instant;
import com.holos.domain.CallIntent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * The tenant-scoped call-history read path — reads {@code call_sessions} directly rather than
 * either of this codebase's two existing "list of calls" sources: the operations dashboard's
 * in-memory, 30-row-capped {@code DashboardService} view (built for an at-a-glance ops screen, not
 * for browsing history), and {@code holos_analytics.call_events}/{@code call_summary_mv} in
 * ClickHouse (checked against its actual schema first: it carries only {@code min}/{@code max}
 * timestamps and an event count per call, none of the caller/intent/escalation/verification detail
 * a call list actually needs — that detail only ever lived in Postgres). {@code call_sessions} is
 * the complete, durable source: {@code DurableCallSessionPersistence.complete} upserts every call's
 * row to {@code status=COMPLETED} with {@code endedAt} set, so this table (not the bounded
 * in-memory deque) is the real history.
 */
@Service
public class CallHistoryService {

    private final CallSessionRepository repository;
    private final CallTranscriptEntryRepository transcriptEntryRepository;

    public CallHistoryService(
            CallSessionRepository repository, CallTranscriptEntryRepository transcriptEntryRepository) {
        this.repository = repository;
        this.transcriptEntryRepository = transcriptEntryRepository;
    }

    public Page<CallSessionRecord> listForTenant(String tenantId, CallSessionStatus status, Pageable pageable) {
        return status == null
                ? repository.findByTenantIdOrderByStartedAtDesc(tenantId, pageable)
                : repository.findByTenantIdAndStatusOrderByStartedAtDesc(tenantId, status, pageable);
    }

    public Page<CallSessionRecord> search(
            String tenantId, CallSessionStatus status, CallIntent intent, String agentVersionId,
            Instant from, Instant to, String query, Pageable pageable
    ) {
        return repository.search(tenantId, status, intent, blankToNull(agentVersionId), from, to, blankToNull(query), pageable);
    }

    public List<CallSessionRecord> searchAll(
            String tenantId, CallSessionStatus status, CallIntent intent, String agentVersionId,
            Instant from, Instant to, String query
    ) {
        return repository.searchAll(tenantId, status, intent, blankToNull(agentVersionId), from, to, blankToNull(query));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /**
     * Filters by tenant and session id together (see {@link CallSessionRepository
     * #findBySessionIdAndTenantId}), so a call belonging to another tenant 404s exactly like one
     * that was never a real call at all.
     */
    public CallSessionRecord requireCall(String tenantId, String sessionId) {
        return repository.findBySessionIdAndTenantId(sessionId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Unknown call: " + sessionId));
    }

    /**
     * {@link CallTranscriptEntry} carries no {@code tenantId} column of its own — it's joined to
     * {@code call_sessions} only by the shared {@code session_id} string, not a formal foreign key
     * (see {@code CallTranscriptEntryRepository}). {@link #requireCall} is what actually enforces
     * tenant ownership here: a transcript can only ever be reached through a session id this tenant
     * is confirmed to own.
     */
    public List<CallTranscriptEntry> transcriptForCall(String tenantId, String sessionId) {
        requireCall(tenantId, sessionId);
        return transcriptEntryRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
    }
}
