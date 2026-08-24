package com.holos.agent;

import java.util.List;
import java.util.Map;

/**
 * Overwrites a DRAFT version's own content in place — see {@code AgentVersionService.updateDraft}.
 * Full-replace semantics, matching {@link AgentVersionCreateRequest} exactly (minus
 * {@code agentType}, which a version's type is fixed from creation and this request can never
 * change): whatever this request carries becomes the draft's entire content, and an omitted field
 * lands at unset, not "unchanged." The graph editor always sends its complete current form state on
 * every autosave, never a partial diff, so this is never surprising in practice — a client sending
 * a genuine partial update would need to read the version first and merge, the same as any other
 * PUT-shaped API in this codebase.
 */
public record AgentVersionUpdateRequest(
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

    /** Source compatibility for clients that do not send an explicit tool allowlist. */
    public AgentVersionUpdateRequest(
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
        this(promptText, graph, voiceId, languageCode, llmModel, welcomeMessage, whoSpeaksFirst,
                pauseBeforeSpeakingMs, interruptionSensitivity, reminderIntervalSeconds, reminderCount,
                voicemailDetectionEnabled, ivrHangupEnabled, dataRetentionPolicy, piiHandling,
                dynamicVariables, List.of());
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
