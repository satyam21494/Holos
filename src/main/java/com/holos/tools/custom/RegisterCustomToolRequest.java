package com.holos.tools.custom;

import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * {@code timeoutMs}/{@code maxAttempts} are bounded here as well as in the service because they
 * govern a real outbound HTTP call the platform makes on a tenant's behalf — an unbounded timeout
 * is a way to hold a call thread open indefinitely.
 */
public record RegisterCustomToolRequest(
        @NotBlank @Size(max = 100) String toolName,
        @NotBlank @Size(max = 500) String description,
        Set<IndustryType> industries,
        @NotBlank @Size(max = 1000) String endpointUrl,
        @NotBlank @Size(max = 8000) String requestSchemaJson,
        @NotNull ToolAuthLevel authLevel,
        @NotNull ToolPiiClass piiClass,
        @NotNull ToolIdempotency idempotency,
        boolean confirmationRequired,
        @Min(100) @Max(30000) int timeoutMs,
        @Min(1) @Max(5) int maxAttempts
) {
}
