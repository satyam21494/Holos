package com.holos.dashboard;

import com.holos.domain.CallIntent;
import com.holos.domain.CallSessionSnapshot;
import com.holos.domain.EscalationReason;
import java.time.Instant;

public record CallDashboardRow(
        String sessionId,
        String tenantId,
        String callerPhoneNumber,
        String customerId,
        String status,
        CallIntent intent,
        boolean escalationRequired,
        EscalationReason escalationReason,
        Instant startedAt,
        Instant endedAt,
        long handlingTimeSeconds,
        String lastToolName,
        String lastToolReference
) {

    static CallDashboardRow from(CallSessionSnapshot session, String status, Instant now) {
        return new CallDashboardRow(
                session.sessionId(),
                session.tenantId(),
                session.callerPhoneNumber(),
                session.customerId(),
                status,
                session.currentIntent(),
                session.escalationRequired(),
                session.escalationReason(),
                session.startedAt(),
                session.endedAt(),
                session.handlingTimeSeconds(now),
                session.lastToolName(),
                session.lastToolReference()
        );
    }
}
