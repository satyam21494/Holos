package com.holos.vibe;

import com.holos.agent.AgentVersionResponse;

public record VibeFlowApplyResponse(VibeFlowGenerationResponse generation, AgentVersionResponse version) {
}
