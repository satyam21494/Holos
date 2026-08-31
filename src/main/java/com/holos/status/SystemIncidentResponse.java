package com.holos.status;

import java.time.Instant;
import java.util.List;

/** {@code certInReportedBy}/{@code certInReference} are deliberately not exposed here -- who filed
 * an internal compliance report and what CERT-In's own acknowledgement reference was is an
 * internal detail, not something a public status page or even a routine admin list needs;
 * {@link SystemIncidentAdminController#certInReportDraft} is the one place that shows them, to the
 * roles that actually own filing the report. */
public record SystemIncidentResponse(
        Long id,
        String title,
        SystemIncidentSeverity severity,
        SystemIncidentStatus status,
        Instant createdAt,
        Instant resolvedAt,
        List<SystemIncidentUpdateResponse> updates,
        boolean certInReportable,
        CertInIncidentCategory certInCategory,
        Instant certInDeadline,
        Instant certInReportedAt
) {
}
