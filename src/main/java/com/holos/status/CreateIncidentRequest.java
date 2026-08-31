package com.holos.status;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code message} becomes the incident's first {@link SystemIncidentUpdate}, at {@link
 * SystemIncidentStatus#INVESTIGATING} -- every incident starts there; there is no "create already
 * resolved" shortcut, since that isn't a real incident a tenant would have seen.
 *
 * <p>{@code certInReportable}/{@code certInCategory} are optional -- only a human who has decided
 * this incident matches one of CERT-In's 20 mandatorily-reportable categories (Annexure I,
 * {@link CertInIncidentCategory}) should set them; most incidents (a routine provider blip, a
 * brief latency spike) are real incidents but not CERT-In-reportable ones. When {@code
 * certInReportable} is {@code true}, {@code certInCategory} is required -- the 6-hour clock (see
 * {@link SystemIncident#getCertInDeadline()}) starts the moment this incident is created either
 * way, so there is no category to leave for later. */
public record CreateIncidentRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull SystemIncidentSeverity severity,
        @NotBlank @Size(max = 2000) String message,
        boolean certInReportable,
        CertInIncidentCategory certInCategory
) {
    @AssertTrue(message = "certInCategory is required when certInReportable is true")
    boolean isCertInCategoryPresentWhenReportable() {
        return !certInReportable || certInCategory != null;
    }
}
