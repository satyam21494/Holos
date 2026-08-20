package com.holos.conductor;

/** What Conductor actually created — a real {@code AgentDefinition} and its first
 * {@code SINGLE_PROMPT} {@code AgentVersion}, not a preview. {@code promptText} is echoed back so
 * the caller can show what was generated without a second round trip; there is nowhere in the
 * product today to edit a {@code SINGLE_PROMPT} version, so this response is the only place a
 * builder sees it. */
public record DraftAgentResponse(String agentId, String name, String versionId, String promptText) {
}
