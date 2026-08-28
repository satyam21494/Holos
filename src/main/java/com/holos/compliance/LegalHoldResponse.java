package com.holos.compliance;

import com.holos.sessions.CallSessionRecord;
import java.time.Instant;

public record LegalHoldResponse(
        String sessionId,
        boolean legalHold,
        String reason,
        Instant setAt,
        String setBy,
        Instant releasedAt,
        String releasedBy
) {

    public static LegalHoldResponse from(CallSessionRecord record) {
        return new LegalHoldResponse(
                record.getSessionId(),
                record.isLegalHold(),
                record.getLegalHoldReason(),
                record.getLegalHoldSetAt(),
                record.getLegalHoldSetBy(),
                record.getLegalHoldReleasedAt(),
                record.getLegalHoldReleasedBy()
        );
    }
}
