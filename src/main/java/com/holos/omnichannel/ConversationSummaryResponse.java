package com.holos.omnichannel;

import java.time.Instant;

public record ConversationSummaryResponse(
        String id,
        String externalSessionId,
        ConversationChannel channel,
        ConversationStatus status,
        String customerId,
        String phoneNumber,
        Long campaignId,
        String intent,
        String summary,
        int messageCount,
        Instant startedAt,
        Instant lastActivityAt
) {
}
