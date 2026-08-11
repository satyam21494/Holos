package com.bankvoiceagent.service;

import java.util.Map;

public record ToolCallResult(
        String toolName,
        boolean executed,
        boolean success,
        String referenceId,
        String userMessage,
        Map<String, Object> safePayload
) {

    public static ToolCallResult notExecuted(String message) {
        return new ToolCallResult(null, false, false, null, message, Map.of());
    }
}
