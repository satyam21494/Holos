package com.holos.status;

import java.time.Instant;

/** Deliberately omits {@link SystemIncidentUpdate#getPostedBy()} -- who inside Holos posted an
 * update is not something a public status page shows, the same way real status-page products
 * never attribute updates to a named individual. */
public record SystemIncidentUpdateResponse(SystemIncidentStatus status, String message, Instant postedAt) {
    public static SystemIncidentUpdateResponse from(SystemIncidentUpdate update) {
        return new SystemIncidentUpdateResponse(update.getStatus(), update.getMessage(), update.getPostedAt());
    }
}
