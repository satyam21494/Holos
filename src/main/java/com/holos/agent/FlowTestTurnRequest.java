package com.holos.agent;

import jakarta.validation.constraints.NotBlank;

public record FlowTestTurnRequest(@NotBlank String text) {
}
