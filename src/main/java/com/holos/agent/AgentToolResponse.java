package com.holos.agent;

import com.holos.tools.RegisteredTool;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;

/** Safe, builder-facing tool metadata. It intentionally contains no custom webhook credentials. */
public record AgentToolResponse(
        String name,
        String description,
        String source,
        String workflowKey,
        ToolAuthLevel authLevel,
        ToolPiiClass piiClass,
        ToolIdempotency idempotency,
        boolean confirmationRequired,
        long timeoutMs,
        int maxAttempts,
        String auditEventType,
        boolean handoffOnFailure,
        boolean enabled
) {

    public static AgentToolResponse builtIn(RegisteredTool tool) {
        return from(tool, "BUILT_IN");
    }

    public static AgentToolResponse custom(RegisteredTool tool) {
        return from(tool, "CUSTOM");
    }

    private static AgentToolResponse from(RegisteredTool tool, String source) {
        return new AgentToolResponse(
                tool.name(),
                tool.description(),
                source,
                tool.workflowKey(),
                tool.authLevel(),
                tool.piiClass(),
                tool.idempotency(),
                tool.confirmationRequired(),
                tool.timeout().toMillis(),
                tool.maxAttempts(),
                tool.auditEventType(),
                tool.handoffOnFailure(),
                true
        );
    }
}
