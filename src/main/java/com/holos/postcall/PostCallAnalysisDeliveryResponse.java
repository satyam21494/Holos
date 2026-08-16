package com.holos.postcall;

import java.time.Instant;

public record PostCallAnalysisDeliveryResponse(
        String deliveryId,
        String resultId,
        String webhookUrl,
        PostCallAnalysisDeliveryStatus status,
        int attempts,
        String lastError,
        Instant createdAt,
        Instant deliveredAt
) {

    public static PostCallAnalysisDeliveryResponse from(PostCallAnalysisDelivery delivery) {
        return new PostCallAnalysisDeliveryResponse(
                delivery.getDeliveryId(),
                delivery.getResultId(),
                delivery.getWebhookUrl(),
                delivery.getStatus(),
                delivery.getAttempts(),
                delivery.getLastError(),
                delivery.getCreatedAt(),
                delivery.getDeliveredAt()
        );
    }
}
