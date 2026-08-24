package com.holos.agent;

import jakarta.validation.constraints.NotBlank;

public record AgentVersionPublishRequest(@NotBlank String publishedBy) {
}
