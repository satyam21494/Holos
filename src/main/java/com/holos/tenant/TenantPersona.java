package com.holos.tenant;

/**
 * What the tenant told signup best describes them — used only to steer onboarding copy and
 * Conductor's default framing (see {@code com.holos.conductor}), never to gate access. Optional:
 * a tenant onboarded without answering this question is simply {@code null}, not defaulted.
 */
public enum TenantPersona {
    BUSINESS,
    AGENCY,
    DEVELOPER,
    OTHER
}
