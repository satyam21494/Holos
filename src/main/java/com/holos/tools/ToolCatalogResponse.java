package com.holos.tools;

import com.holos.industry.IndustryType;
import java.util.Set;

/** Safe, operator-facing metadata for the Tools/functions/MCP builder panel. */
public record ToolCatalogResponse(
        String toolName,
        String description,
        String source,
        String protocol,
        String workflowKey,
        ToolAuthLevel authLevel,
        ToolPiiClass piiClass,
        ToolIdempotency idempotency,
        boolean confirmationRequired,
        long timeoutMs,
        int maxAttempts,
        Set<String> industries,
        String customToolId,
        boolean enabled
) {

    public static ToolCatalogResponse builtIn(RegisteredTool tool) {
        return new ToolCatalogResponse(
                tool.name(),
                tool.description(),
                "FUNCTION",
                "BUILT_IN",
                tool.workflowKey(),
                tool.authLevel(),
                tool.piiClass(),
                tool.idempotency(),
                tool.confirmationRequired(),
                tool.timeout().toMillis(),
                tool.maxAttempts(),
                tool.industries().stream().map(IndustryType::slug).collect(java.util.stream.Collectors.toUnmodifiableSet()),
                null,
                true
        );
    }

    public static ToolCatalogResponse custom(com.holos.tools.custom.CustomToolDefinition definition) {
        return new ToolCatalogResponse(
                definition.getToolName(),
                definition.getDescription(),
                "CUSTOM",
                "WEBHOOK",
                null,
                definition.getAuthLevel(),
                definition.getPiiClass(),
                definition.getIdempotency(),
                definition.isConfirmationRequired(),
                definition.getTimeoutMs(),
                definition.getMaxAttempts(),
                definition.industrySet().stream().map(IndustryType::slug).collect(java.util.stream.Collectors.toUnmodifiableSet()),
                definition.getCustomToolId(),
                definition.isEnabled()
        );
    }
}
