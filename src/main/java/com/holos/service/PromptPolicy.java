package com.holos.service;

import java.util.List;

public record PromptPolicy(
        String systemInstructions,
        List<ToolDefinition> tools
) {
}
