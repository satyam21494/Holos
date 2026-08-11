package com.bankvoiceagent.industry.consumer;

import java.time.Instant;

public record ConsumerServiceRequestResponse(
        String requestId,
        String tenantId,
        String customerReference,
        ConsumerRequestType type,
        String summary,
        String externalReference,
        ConsumerRequestStatus status,
        Instant createdAt
) {

    public static ConsumerServiceRequestResponse from(ConsumerServiceRequestRecord request) {
        return new ConsumerServiceRequestResponse(
                request.getRequestId(),
                request.getTenantId(),
                request.getCustomerReference(),
                request.getType(),
                request.getSummary(),
                request.getExternalReference(),
                request.getStatus(),
                request.getCreatedAt()
        );
    }
}
