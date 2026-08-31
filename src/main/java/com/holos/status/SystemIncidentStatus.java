package com.holos.status;

/** The real timeline stage of an incident, not a boolean -- the same "we know, we're on it"
 * progression a tenant reads during an outage (docs/production-launch-roadmap.md's H3). Ordered
 * roughly by how the incident actually progresses, though {@link #MONITORING} is a deliberate
 * step back down in severity language after a fix is applied, before full {@link #RESOLVED}. */
public enum SystemIncidentStatus {
    INVESTIGATING,
    IDENTIFIED,
    MONITORING,
    RESOLVED
}
