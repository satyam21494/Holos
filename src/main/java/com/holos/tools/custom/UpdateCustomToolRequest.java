package com.holos.tools.custom;

import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import jakarta.validation.constraints.*;
import java.util.Set;

public record UpdateCustomToolRequest(
        @NotBlank @Size(max = 500) String description,
        Set<IndustryType> industries,
        @NotBlank @Size(max = 1000) String endpointUrl,
        @NotBlank @Size(max = 8000) String requestSchemaJson,
        @Size(max = 8000) String responseSchemaJson,
        @NotNull ToolAuthLevel authLevel,
        @NotNull ToolPiiClass piiClass,
        @NotNull ToolIdempotency idempotency,
        boolean confirmationRequired,
        @Min(100) @Max(30000) int timeoutMs,
        @Min(1) @Max(5) int maxAttempts,
        @Size(max = 80) String credentialId,
        @Min(0) Long expectedRevision,
        Boolean enabled
) {}
