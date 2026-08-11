package com.bankvoiceagent.industry.workflow;

import com.bankvoiceagent.industry.IndustryType;
import java.time.Instant;

public record IndustryWorkflowResponse(
        String requestId,
        String tenantId,
        IndustryType industry,
        String workflowKey,
        String customerReference,
        String summary,
        String externalReference,
        IndustryWorkflowRequestStatus status,
        Instant createdAt
) {

    public static IndustryWorkflowResponse from(IndustryWorkflowRequestRecord request) {
        return new IndustryWorkflowResponse(
                request.getRequestId(),
                request.getTenantId(),
                request.getIndustry(),
                request.getWorkflowKey(),
                request.getCustomerReference(),
                request.getSummary(),
                request.getExternalReference(),
                request.getStatus(),
                request.getCreatedAt()
        );
    }
}
