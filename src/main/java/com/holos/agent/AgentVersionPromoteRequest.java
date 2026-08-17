package com.holos.agent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AgentVersionPromoteRequest(
        @NotNull AgentVersionStatus target,
        @NotBlank String promotedBy
) {
}
