package com.holos.agent;

import jakarta.validation.constraints.NotNull;

/**
 * Creates a new {@link AgentVersion} — always a new one, never an edit: {@link AgentVersion}'s
 * type/prompt/graph fields are immutable once created (see its own javadoc), so "write" here means
 * "author a new draft," not "patch an existing version's graph in place."
 *
 * <p>Exactly one of {@code promptText}/{@code graph} is required, depending on {@code agentType} —
 * a cross-field rule this codebase doesn't have a bean-validation annotation for, so
 * {@link AgentController} checks it explicitly, the same "validate in code, not in an annotation
 * that can't express it" choice {@code QaRubricService.configureSampling} already makes for its own
 * cross-field rules.
 *
 * <p>{@code voiceId}/{@code languageCode}/{@code llmModel} are all optional — omitting them (or the
 * whole {@link AgentVoiceConfig} they become) leaves the version at {@link AgentVoiceConfig#UNSET},
 * meaning "use the platform default for this tenant's market," unchanged from before this field
 * existed. Their own shape is validated inside {@link AgentVoiceConfig}'s compact constructor, not
 * here — one place to get that right rather than two.
 */
public record AgentVersionCreateRequest(
        @NotNull AgentType agentType,
        String promptText,
        FlowGraph graph,
        String voiceId,
        String languageCode,
        String llmModel
) {

    public AgentVoiceConfig voiceConfig() {
        return new AgentVoiceConfig(voiceId, languageCode, llmModel);
    }
}
