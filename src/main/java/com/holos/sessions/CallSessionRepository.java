package com.holos.sessions;

import java.util.List;
import java.util.Optional;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CallSessionRepository extends JpaRepository<CallSessionRecord, Long> {

    Optional<CallSessionRecord> findBySessionId(String sessionId);

    /**
     * Filters by tenant and session id together, so a call belonging to another tenant and one
     * that was never a real call at all are indistinguishable to the caller — the same natural-key
     * discipline every other tenant-scoped lookup in this codebase already applies.
     */
    Optional<CallSessionRecord> findBySessionIdAndTenantId(String sessionId, String tenantId);

    List<CallSessionRecord> findByStatusOrderByStartedAtDesc(CallSessionStatus status);

    List<CallSessionRecord> findByStatusOrderByStartedAtDesc(CallSessionStatus status, Pageable pageable);

    /**
     * Genuinely paginated, unlike the read-only controllers Stage 4 built ({@code QaController}
     * etc. return "every result the tenant has," unpaginated) — {@code call_sessions} has no
     * retention/purge job (see {@code ComplianceService}) and grows without bound for as long as a
     * tenant keeps taking calls, so "every call" is not a safe default here the way it is for QA
     * results or post-call analysis rows.
     */
    Page<CallSessionRecord> findByTenantIdOrderByStartedAtDesc(String tenantId, Pageable pageable);

    Page<CallSessionRecord> findByTenantIdAndStatusOrderByStartedAtDesc(
            String tenantId, CallSessionStatus status, Pageable pageable);

    List<CallSessionRecord> findByTenantIdAndStartedAtBetweenOrderByStartedAtAsc(
            String tenantId, Instant from, Instant to);

    long countByEscalationRequired(boolean escalationRequired);

    long countByRecordingConsentCaptured(boolean recordingConsentCaptured);

    long countByLegalHold(boolean legalHold);

    @Query("select count(session) from CallSessionRecord session where session.retentionUntil is not null and session.retentionUntil < CURRENT_TIMESTAMP and session.legalHold = false")
    long countExpiredRetentionWithoutLegalHold();

}
