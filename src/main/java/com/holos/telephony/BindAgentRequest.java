package com.holos.telephony;

import jakarta.validation.constraints.NotBlank;

/** {@code agentId} is the external {@code AgentDefinition.agentId} (e.g. {@code "agt_..."}), the
 * same identifier the agent-authoring API already exposes -- not the internal database id. */
public record BindAgentRequest(@NotBlank String agentId) {
}
