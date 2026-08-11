package com.bankvoiceagent.card;

import java.time.Instant;

public record CardBlockResponse(
        String caseId,
        String customerId,
        CardBlockStatus status,
        String maskedCardReference,
        String message,
        Instant createdAt
) {

    static CardBlockResponse from(CardBlockCase cardBlockCase, String message) {
        return new CardBlockResponse(
                cardBlockCase.getCaseId(),
                cardBlockCase.getCustomerId(),
                cardBlockCase.getStatus(),
                cardBlockCase.getMaskedCardReference(),
                message,
                cardBlockCase.getCreatedAt()
        );
    }
}
