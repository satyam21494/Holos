package com.holos.status;

/** The coarse, public rollup {@link SystemStatusService#currentHealth} computes -- deliberately
 * not a proxy for Spring Boot Actuator's own {@code HealthEndpoint}, whose component-level detail
 * (hostnames, dependency versions, disk paths) is exactly what a public, unauthenticated status
 * page must never leak. This is a small, fixed vocabulary computed fresh from real signals (a
 * live database check, active incident severity), not forwarded from anything internal. */
public enum SystemHealth {
    OPERATIONAL,
    DEGRADED_PERFORMANCE,
    MAJOR_OUTAGE
}
