package com.holos.omnichannel;

import java.util.List;

public record ConversationDetailResponse(
        ConversationSummaryResponse session,
        List<ConversationMessageResponse> messages
) {
}
