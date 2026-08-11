package com.bankvoiceagent.dashboard;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DashboardSummary(
        Instant generatedAt,
        long activeCalls,
        long completedCalls,
        long totalCalls,
        long escalations,
        long blockedCardCases,
        double averageHandlingTimeSeconds,
        Map<String, Long> intents,
        List<CallDashboardRow> calls,
        List<CardBlockDashboardRow> blockedCardCaseRows,
        List<AuditLogRow> auditLogs
) {
}
