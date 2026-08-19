package com.holos.provider.telephony;

/** Where a tenant's India SMS DLT registration sits in its real-world regulatory pipeline.
 * Strictly forward -- the same one-way-promotion discipline {@code AgentVersionStatus} already
 * establishes in this codebase -- since a DLT platform's own approval process only ever moves a
 * step forward (or gets rejected and resubmitted at that same step; this codebase does not model
 * rejection as a distinct status, since resubmission just re-triggers the same submit call). Each
 * step past {@link #NOT_STARTED} corresponds to something that genuinely has to happen on a real
 * DLT platform (Jio TrueConnect, Airtel SmartPing, etc.) outside this codebase -- see
 * {@link TenantDltRegistrationService}'s own javadoc for what Holos can and cannot do at each one. */
public enum DltRegistrationStatus {
    NOT_STARTED,
    ENTITY_SUBMITTED,
    ENTITY_APPROVED,
    SENDER_ID_SUBMITTED,
    SENDER_ID_APPROVED,
    TEMPLATE_SUBMITTED,
    TEMPLATE_APPROVED,
    ACTIVE
}
