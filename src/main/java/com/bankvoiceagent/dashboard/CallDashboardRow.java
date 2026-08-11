package com.bankvoiceagent.dashboard;

import com.bankvoiceagent.domain.CallIntent;
import com.bankvoiceagent.domain.CallSessionSnapshot;
import com.bankvoiceagent.domain.EscalationReason;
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
