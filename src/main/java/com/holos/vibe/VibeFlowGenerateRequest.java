package com.holos.vibe;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record VibeFlowGenerateRequest(
        @NotBlank @Size(max = 4000) String objective,
        @Size(max = 4000) String context,
        @Size(max = 80) String baseVersionId,
        @Size(max = 20) List<@NotBlank @Size(max = 120) String> toolBindings,
        @Size(max = 120) String requestedBy
) {
}
