package com.holos.agent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentDefinitionCreateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 80) String industry
) {
}
