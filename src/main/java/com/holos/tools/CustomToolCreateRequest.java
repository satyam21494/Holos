package com.holos.tools;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.Set;

public record CustomToolCreateRequest(
        @NotBlank String toolName,
        @NotBlank String description,
        Set<String> industries,
        @NotBlank String endpointUrl,
        @NotBlank String requestSchemaJson,
        @NotNull ToolAuthLevel authLevel,
        @NotNull ToolPiiClass piiClass,
        @NotNull ToolIdempotency idempotency,
        boolean confirmationRequired,
        @Positive int timeoutMs,
        @Positive int maxAttempts
) {
}
