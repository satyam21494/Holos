package com.holos.agent;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Creates a new {@link AgentVersion} — always a new one, never an edit: outside of a DRAFT (see
 * {@code AgentVersionService.updateDraft}), a version's content is immutable once created, so
 * "write" here means "author a new draft," not "patch an existing version in place."
 *
 * <p>Exactly one of {@code promptText}/{@code graph} is required, depending on {@code agentType} —
 * a cross-field rule this codebase doesn't have a bean-validation annotation for, so
 * {@link AgentController} checks it explicitly, the same "validate in code, not in an annotation
 * that can't express it" choice {@code QaRubricService.configureSampling} already makes for its own
 * cross-field rules.
 *
 * <p>Every field below {@code graph} is optional — omitting all of them (or the whole
 * {@link AgentVoiceConfig}/{@link AgentBehaviorConfig} they become) leaves the version at
 * {@code UNSET}, meaning "use the platform default," unchanged from before these fields existed.
 * Their own shape is validated inside each config's compact constructor, not here — one place to
 * get that right rather than several.
 */
public record AgentVersionCreateRequest(
        @NotNull AgentType agentType,
        String promptText,
        FlowGraph graph,
        String voiceId,
        String languageCode,
        String llmModel,
        String welcomeMessage,
        WhoSpeaksFirst whoSpeaksFirst,
        Integer pauseBeforeSpeakingMs,
        Integer interruptionSensitivity,
        Integer reminderIntervalSeconds,
        Integer reminderCount,
        Boolean voicemailDetectionEnabled,
        Boolean ivrHangupEnabled,
        DataRetentionPolicy dataRetentionPolicy,
        PiiHandling piiHandling,
        Map<String, String> dynamicVariables,
        List<String> toolBindings
) {

    /** Source compatibility for API clients compiled before explicit tool allowlists existed. */
    public AgentVersionCreateRequest(
            AgentType agentType,
            String promptText,
            FlowGraph graph,
            String voiceId,
            String languageCode,
            String llmModel,
            String welcomeMessage,
            WhoSpeaksFirst whoSpeaksFirst,
            Integer pauseBeforeSpeakingMs,
            Integer interruptionSensitivity,
            Integer reminderIntervalSeconds,
            Integer reminderCount,
            Boolean voicemailDetectionEnabled,
            Boolean ivrHangupEnabled,
            DataRetentionPolicy dataRetentionPolicy,
            PiiHandling piiHandling,
            Map<String, String> dynamicVariables
    ) {
        this(agentType, promptText, graph, voiceId, languageCode, llmModel, welcomeMessage,
                whoSpeaksFirst, pauseBeforeSpeakingMs, interruptionSensitivity,
                reminderIntervalSeconds, reminderCount, voicemailDetectionEnabled, ivrHangupEnabled,
                dataRetentionPolicy, piiHandling, dynamicVariables, List.of());
    }

    public AgentVoiceConfig voiceConfig() {
        return new AgentVoiceConfig(voiceId, languageCode, llmModel);
    }

    public AgentBehaviorConfig behaviorConfig() {
        return new AgentBehaviorConfig(
                welcomeMessage, whoSpeaksFirst, pauseBeforeSpeakingMs, interruptionSensitivity,
                reminderIntervalSeconds, reminderCount, voicemailDetectionEnabled, ivrHangupEnabled,
                dataRetentionPolicy, piiHandling
        );
    }
}
