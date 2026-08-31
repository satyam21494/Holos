package com.holos.status;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PostIncidentUpdateRequest(
        @NotNull SystemIncidentStatus status,
        @NotBlank @Size(max = 2000) String message
) {
}
