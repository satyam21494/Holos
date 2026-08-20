package com.holos.agent;

/**
 * How long this agent's calls should be kept — the authored setting, not the enforcement. A real,
 * tenant-wide retention mechanism already exists ({@code CallSessionRecord.retentionUntil},
 * counted by {@code ComplianceService}), but it is not yet parameterized by this field — this
 * records the author's choice; wiring it into session creation so a specific agent's calls actually
 * expire on this schedule is a separate, tracked follow-up, the same "configuration layer now,
 * enforcement wiring later" split {@link AgentVoiceConfig} already applies to voice/model routing.
 */
public enum DataRetentionPolicy {
    KEEP_FOREVER,
    DAYS_30,
    DAYS_90,
    DAYS_365
}
