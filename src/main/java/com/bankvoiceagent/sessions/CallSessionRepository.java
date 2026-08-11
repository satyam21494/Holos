package com.bankvoiceagent.sessions;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CallSessionRepository extends JpaRepository<CallSessionRecord, Long> {

    Optional<CallSessionRecord> findBySessionId(String sessionId);

    List<CallSessionRecord> findByStatusOrderByStartedAtDesc(CallSessionStatus status);

    List<CallSessionRecord> findByStatusOrderByStartedAtDesc(CallSessionStatus status, Pageable pageable);

    long countByEscalationRequired(boolean escalationRequired);

    long countByRecordingConsentCaptured(boolean recordingConsentCaptured);

    long countByLegalHold(boolean legalHold);

    @Query("select count(session) from CallSessionRecord session where session.retentionUntil is not null and session.retentionUntil < CURRENT_TIMESTAMP and session.legalHold = false")
    long countExpiredRetentionWithoutLegalHold();

}
