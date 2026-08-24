package com.holos.monitoring;

import java.time.Instant;

public record LiveToolCall(
        String toolCallId,
        String toolName,
        String referenceId,
        String status,
        Instant startedAt,
        Instant completedAt
) {}
