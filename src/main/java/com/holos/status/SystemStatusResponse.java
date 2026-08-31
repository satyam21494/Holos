package com.holos.status;

import java.util.List;

public record SystemStatusResponse(
        SystemHealth health,
        List<SystemIncidentResponse> activeIncidents,
        List<SystemIncidentResponse> recentIncidents
) {
}
