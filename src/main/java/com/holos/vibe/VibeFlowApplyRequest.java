package com.holos.vibe;

import jakarta.validation.constraints.Size;

public record VibeFlowApplyRequest(@Size(max = 120) String appliedBy) {
}
