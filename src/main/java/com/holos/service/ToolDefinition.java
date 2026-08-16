package com.holos.service;

public record ToolDefinition(
        String name,
        String description,
        String requiredVerification,
        String auditEvent
) {
}
