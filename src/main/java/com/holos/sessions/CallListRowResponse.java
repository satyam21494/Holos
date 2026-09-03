package com.holos.sessions;

import com.holos.domain.CallIntent;
import com.holos.domain.CustomerVerification;
import com.holos.domain.EscalationReason;
import java.time.Duration;
import java.time.Instant;

public record CallListRowResponse(
        String sessionId,
        String tenantId,
        String callerPhoneNumber,
        String customerId,
        CallSessionStatus status,
        CallIntent currentIntent,
        CustomerVerification verification,
        boolean escalationRequired,
        EscalationReason escalationReason,
        Instant startedAt,
        Instant endedAt,
        Long durationSeconds,
        String lastToolName,
        String lastToolReference,
        String agentVersionId,
        double confidence
) {

    /** Built from {@link CallSessionRecord#toSnapshot()} rather than duplicating its field mapping. */
    public static CallListRowResponse from(CallSessionRecord record) {
        var snapshot = record.toSnapshot();
        Long durationSeconds = snapshot.endedAt() == null
                ? null
                : Duration.between(snapshot.startedAt(), snapshot.endedAt()).toSeconds();
        return new CallListRowResponse(
                snapshot.sessionId(),
                snapshot.tenantId(),
                snapshot.callerPhoneNumber(),
                snapshot.customerId(),
                record.getStatus(),
                snapshot.currentIntent(),
                record.getVerification(),
                snapshot.escalationRequired(),
                snapshot.escalationReason(),
                snapshot.startedAt(),
                snapshot.endedAt(),
                durationSeconds,
                snapshot.lastToolName(),
                snapshot.lastToolReference(),
                record.getAgentVersionId(),
                record.getConfidence()
        );
    }
}
