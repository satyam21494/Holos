package com.holos.agent;

/** What happened to a version's place in the release lifecycle. */
public enum AgentVersionEventType {
    /** Moved forward: DRAFT -> STAGING -> PRODUCTION, or archived. */
    PROMOTED,
    /** Restored to PRODUCTION by a rollback. */
    ROLLED_BACK_TO,
    /** Archived because a rollback replaced it. */
    ROLLED_OFF
}
