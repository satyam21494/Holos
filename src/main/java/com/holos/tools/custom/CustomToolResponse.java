package com.holos.tools.custom;

import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import java.time.Instant;
import java.util.Set;

/** Deliberately carries no secret: a custom tool holds an endpoint URL and a schema, never
 * credentials, so the whole record is safe to return. */
public record CustomToolResponse(
        String customToolId,
        String tenantId,
        String toolName,
        String description,
        Set<IndustryType> industries,
        String endpointUrl,
        String requestSchemaJson,
        ToolAuthLevel authLevel,
        ToolPiiClass piiClass,
        ToolIdempotency idempotency,
        boolean confirmationRequired,
        int timeoutMs,
        int maxAttempts,
        boolean enabled,
        Instant createdAt,
        String responseSchemaJson,
        String credentialId,
        long revision
) {

    public static CustomToolResponse from(CustomToolDefinition definition) {
        return new CustomToolResponse(
                definition.getCustomToolId(),
                definition.getTenantId(),
                definition.getToolName(),
                definition.getDescription(),
                definition.industrySet(),
                definition.getEndpointUrl(),
                definition.getRequestSchemaJson(),
                definition.getAuthLevel(),
                definition.getPiiClass(),
                definition.getIdempotency(),
                definition.isConfirmationRequired(),
                definition.getTimeoutMs(),
                definition.getMaxAttempts(),
                definition.isEnabled(),
                definition.getCreatedAt(),
                definition.getResponseSchemaJson(),
                definition.getCredentialId(),
                definition.getRevision()
        );
    }
}
