package com.holos.status;

import java.time.Instant;
import java.util.List;

public record SystemIncidentResponse(
        Long id,
        String title,
        SystemIncidentSeverity severity,
        SystemIncidentStatus status,
        Instant createdAt,
        Instant resolvedAt,
        List<SystemIncidentUpdateResponse> updates
) {
}
