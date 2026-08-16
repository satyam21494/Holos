package com.holos.dashboard;

import com.holos.card.CardBlockCase;
import com.holos.card.CardBlockStatus;
import java.time.Instant;

public record CardBlockDashboardRow(
        String caseId,
        String customerId,
        String callSessionId,
        String reason,
        String maskedCardReference,
        CardBlockStatus status,
        Instant createdAt,
        Instant updatedAt
) {

    static CardBlockDashboardRow from(CardBlockCase blockCase) {
        return new CardBlockDashboardRow(
                blockCase.getCaseId(),
                blockCase.getCustomerId(),
                blockCase.getCallSessionId(),
                blockCase.getReason(),
                blockCase.getMaskedCardReference(),
                blockCase.getStatus(),
                blockCase.getCreatedAt(),
                blockCase.getUpdatedAt()
        );
    }
}
