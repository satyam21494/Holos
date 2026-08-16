package com.holos.agent;

/**
 * Where a version sits in its promotion lifecycle. Promotion only ever moves forward
 * (DRAFT → STAGING → PRODUCTION); a version does not move backward, it is superseded or archived.
 */
public enum AgentVersionStatus {
    DRAFT,
    STAGING,
    PRODUCTION,
    ARCHIVED
}
