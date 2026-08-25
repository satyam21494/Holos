package com.holos.vibe;

import jakarta.validation.constraints.Size;

public record VibeFlowRejectRequest(
        @Size(max = 120) String rejectedBy,
        @Size(max = 1000) String reason
) {
}
