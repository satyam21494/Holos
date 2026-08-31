package com.holos.status;

import jakarta.validation.constraints.Size;

/** {@code reference} is CERT-In's own acknowledgement/ticket reference from their reply to the
 * filed report, if one was given -- optional, since CERT-In's Directions name no fixed
 * acknowledgement format. */
public record MarkCertInReportedRequest(@Size(max = 300) String reference) {
}
