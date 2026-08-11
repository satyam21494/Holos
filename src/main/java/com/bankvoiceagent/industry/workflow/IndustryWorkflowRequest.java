package com.bankvoiceagent.industry.workflow;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record IndustryWorkflowRequest(
        @NotBlank
        @Pattern(regexp = "[a-z0-9_]{2,80}", message = "workflowKey must use lowercase letters, numbers, and underscores")
        String workflowKey,

        @NotBlank
        @Size(max = 120)
        String customerReference,

        @NotBlank
        @Size(max = 1000)
        String summary,

        @Size(max = 160)
        String externalReference
) {
}
