package com.holos.status;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code message} becomes the incident's first {@link SystemIncidentUpdate}, at {@link
 * SystemIncidentStatus#INVESTIGATING} -- every incident starts there; there is no "create already
 * resolved" shortcut, since that isn't a real incident a tenant would have seen. */
public record CreateIncidentRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull SystemIncidentSeverity severity,
        @NotBlank @Size(max = 2000) String message
) {
}
