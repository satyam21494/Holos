package com.holos.sessions;

import com.holos.domain.CallIntent;
import java.util.List;
import java.util.Optional;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * The operations console needs to browse the durable history without turning a 10,000-call
     * workspace into a client-side sample. Query fields are optional, but every predicate stays
     * tenant-scoped and is executed before pagination.
     */
    @Query("select session from CallSessionRecord session where session.tenantId = :tenantId "
            + "and (:status is null or session.status = :status) "
            + "and (:intent is null or session.currentIntent = :intent) "
            + "and (:agentVersionId is null or session.agentVersionId = :agentVersionId) "
            + "and (:from is null or session.startedAt >= :from) "
            + "and (:to is null or session.startedAt <= :to) "
            + "and (:query is null or lower(session.sessionId) like lower(concat('%', :query, '%')) "
            + "or lower(session.callerPhoneNumber) like lower(concat('%', :query, '%')) "
            + "or lower(session.customerId) like lower(concat('%', :query, '%'))) ")
    Page<CallSessionRecord> search(
            @org.springframework.data.repository.query.Param("tenantId") String tenantId,
            @org.springframework.data.repository.query.Param("status") CallSessionStatus status,
            @org.springframework.data.repository.query.Param("intent") com.holos.domain.CallIntent intent,
            @org.springframework.data.repository.query.Param("agentVersionId") String agentVersionId,
            @org.springframework.data.repository.query.Param("from") Instant from,
            @org.springframework.data.repository.query.Param("to") Instant to,
            @org.springframework.data.repository.query.Param("query") String query,
            Pageable pageable);

    @Query("select session from CallSessionRecord session where session.tenantId = :tenantId "
            + "and (:status is null or session.status = :status) "
            + "and (:intent is null or session.currentIntent = :intent) "
            + "and (:agentVersionId is null or session.agentVersionId = :agentVersionId) "
            + "and (:from is null or session.startedAt >= :from) "
            + "and (:to is null or session.startedAt <= :to) "
            + "and (:query is null or lower(session.sessionId) like lower(concat('%', :query, '%')) "
            + "or lower(session.callerPhoneNumber) like lower(concat('%', :query, '%')) "
            + "or lower(session.customerId) like lower(concat('%', :query, '%'))) order by session.startedAt desc")
    List<CallSessionRecord> searchAll(
            @org.springframework.data.repository.query.Param("tenantId") String tenantId,
            @org.springframework.data.repository.query.Param("status") CallSessionStatus status,
            @org.springframework.data.repository.query.Param("intent") com.holos.domain.CallIntent intent,
            @org.springframework.data.repository.query.Param("agentVersionId") String agentVersionId,
            @org.springframework.data.repository.query.Param("from") Instant from,
            @org.springframework.data.repository.query.Param("to") Instant to,
            @org.springframework.data.repository.query.Param("query") String query);

    List<CallSessionRecord> findByTenantIdAndStartedAtBetweenOrderByStartedAtAsc(
            String tenantId, Instant from, Instant to);

    long countByEscalationRequired(boolean escalationRequired);

    long countByRecordingConsentCaptured(boolean recordingConsentCaptured);

    long countByLegalHold(boolean legalHold);

    @Query("select count(session) from CallSessionRecord session where session.retentionUntil is not null and session.retentionUntil < CURRENT_TIMESTAMP and session.legalHold = false")
    long countExpiredRetentionWithoutLegalHold();

    /** Admin-dashboard cross-tenant search -- every filter optional, so the same query serves an
     * unfiltered "browse everything" page and a narrowed one. {@code query} matches a session id
     * or caller phone number substring, case-insensitively, since a real operator searching from a
     * support ticket usually has one of those two, not an exact tenant+intent+status combination.
     */
    @Query("select session from CallSessionRecord session where "
            + "(:tenantId is null or session.tenantId = :tenantId) and "
            + "(:intent is null or session.currentIntent = :intent) and "
            + "(:status is null or session.status = :status) and "
            + "(:query is null or lower(session.sessionId) like :query or lower(session.callerPhoneNumber) like :query) "
            + "order by session.startedAt desc")
    Page<CallSessionRecord> search(
            @Param("tenantId") String tenantId,
            @Param("intent") CallIntent intent,
            @Param("status") CallSessionStatus status,
            @Param("query") String query,
            Pageable pageable);

    /** Per-tenant summary for the platform leaderboard -- one round trip instead of N. */
    @Query("select session.tenantId as tenantId, count(session) as totalCalls, "
            + "sum(case when session.escalationRequired = true then 1 else 0 end) as escalations "
            + "from CallSessionRecord session group by session.tenantId")
    List<TenantCallSummary> tenantLeaderboard();

    interface TenantCallSummary {
        String getTenantId();
        long getTotalCalls();
        long getEscalations();
    }
}
