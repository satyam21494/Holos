package com.bankvoiceagent.domain;

import java.time.Duration;
import java.time.Instant;

public record CallSessionSnapshot(
        String sessionId,
        String tenantId,
        String callerPhoneNumber,
        String customerId,
        Instant startedAt,
        Instant endedAt,
        CallIntent currentIntent,
        boolean escalationRequired,
        EscalationReason escalationReason,
        String lastToolName,
        String lastToolReference
) {

    public static CallSessionSnapshot active(CallSession session) {
        return new CallSessionSnapshot(
                session.getSessionId(),
                session.getTenantId(),
                session.getCallerPhoneNumber(),
                session.getCustomerId(),
                session.getStartedAt(),
                null,
                session.getCurrentIntent(),
                session.isEscalationRequired(),
                session.getEscalationReason(),
                session.getLastToolName(),
                session.getLastToolReference()
        );
    }

    public static CallSessionSnapshot completed(CallSession session, Instant endedAt) {
        return new CallSessionSnapshot(
                session.getSessionId(),
                session.getTenantId(),
                session.getCallerPhoneNumber(),
                session.getCustomerId(),
                session.getStartedAt(),
                endedAt,
                session.getCurrentIntent(),
                session.isEscalationRequired(),
                session.getEscalationReason(),
                session.getLastToolName(),
                session.getLastToolReference()
        );
    }

    public long handlingTimeSeconds(Instant now) {
        Instant effectiveEnd = endedAt == null ? now : endedAt;
        long seconds = Duration.between(startedAt, effectiveEnd).toSeconds();
        return Math.max(0, seconds);
    }
}
