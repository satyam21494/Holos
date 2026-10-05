package com.holos.agent;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AgentVersionResponse(
        String versionId,
        String agentId,
        int versionNumber,
        AgentVersionStatus status,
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
        Map<String, String> dynamicVariables,
        List<String> toolBindings,
        Instant createdAt,
        Instant promotedAt,
        String promotedBy,
        /** Changes on every write to this version; send it back as {@code If-Match} when saving a draft. */
        long revision
) {

    /** {@code graph} is {@code null} for a {@link AgentType#SINGLE_PROMPT} version, never an empty
     * one. Every voice/behavior field is {@code null} when the version was authored without it —
     * see {@link AgentVoiceConfig#UNSET}/{@link AgentBehaviorConfig#UNSET}. {@code graph} and
     * {@code dynamicVariables} are passed in rather than read from {@code version} directly because
     * deserializing either needs {@code AgentVersionService}'s {@code ObjectMapper}, which this
     * static factory has no access to — the same reason {@code graph} was already a parameter here
     * before this change. */
    public static AgentVersionResponse from(
            AgentVersion version,
            FlowGraph graph,
            Map<String, String> dynamicVariables,
            List<String> toolBindings
    ) {
        return new AgentVersionResponse(
                version.getVersionId(),
                version.getAgentDefinition().getAgentId(),
                version.getVersionNumber(),
                version.getStatus(),
                version.getAgentType(),
                version.getPromptText(),
                graph,
                version.getVoiceId(),
                version.getLanguageCode(),
                version.getLlmModel(),
                version.getWelcomeMessage(),
                version.getWhoSpeaksFirst(),
                version.getPauseBeforeSpeakingMs(),
                version.getInterruptionSensitivity(),
                version.getReminderIntervalSeconds(),
                version.getReminderCount(),
                version.getVoicemailDetectionEnabled(),
                version.getIvrHangupEnabled(),
                version.getDataRetentionPolicy(),
                version.getPiiHandling(),
                dynamicVariables,
                toolBindings,
                version.getCreatedAt(),
                version.getPromotedAt(),
                version.getPromotedBy(),
                version.getRevision()
        );
    }
}
