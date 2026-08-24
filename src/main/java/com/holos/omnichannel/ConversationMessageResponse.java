package com.holos.omnichannel;

import java.time.Instant;

public record ConversationMessageResponse(
        Long id,
        int sequenceNumber,
        ConversationDirection direction,
        String senderType,
        String content,
        ConversationMessageStatus deliveryStatus,
        Instant occurredAt
) {

    public static ConversationMessageResponse from(ConversationMessage message) {
        return new ConversationMessageResponse(
                message.getId(), message.getSequenceNumber(), message.getDirection(),
                message.getSenderType(), message.getRedactedContent(),
                message.getDeliveryStatus(), message.getOccurredAt());
    }
}
