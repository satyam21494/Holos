package com.holos.compliance;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code reason} is required, not optional — a legal hold that blocks a data-subject's own
 * deletion right needs a real, on-record justification, the same way a promotion/publish action
 * elsewhere in this codebase requires a real audited actor rather than an unexplained flag flip.
 * {@code placedBy} is only the fallback used when {@code agent.security.enabled=false} (tests,
 * disabled-security deployments) — see {@code AuthenticatedActor}. */
public record PlaceLegalHoldRequest(
        @NotBlank @Size(max = 500) String reason,
        String placedBy
) {
}
