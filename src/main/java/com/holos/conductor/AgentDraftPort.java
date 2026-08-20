package com.holos.conductor;

import java.util.Optional;

/** Same shape every other model-provider boundary in this codebase already uses ({@code
 * PostCallExtractionPort}, {@code KnowledgeBaseAnswerPort}): {@link Optional#empty()} on any
 * failure, never a thrown exception — a drafting failure is a normal, expected outcome (no API key
 * configured, the model returned something unparseable), not a bug. */
public interface AgentDraftPort {

    Optional<AgentDraft> draft(AgentDraftRequest request);

    String providerName();
}
