package com.holos.omnichannel;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConversationSessionRequest(
        @NotNull ConversationChannel channel,
        @Size(max = 120) String externalSessionId,
        @Size(max = 120) String customerId,
        @Size(max = 30) String phoneNumber,
        Long campaignId,
        @Size(max = 120) String intent,
        @Size(max = 1600) String summary
) {
}
