package com.holos.agent;

/**
 * Everything about how a call opens, how the agent handles silence and interruption, and what it
 * does about voicemail/IVR and data handling — bundled the same way Retell's own editor groups
 * them (Welcome Message, Call Settings, Security & Fallback Settings), because they are all small,
 * independent scalar settings a builder tunes together, unlike voice/language/model which are
 * substantial enough to warrant their own {@link AgentVoiceConfig}.
 *
 * <p>All fields optional; {@link #UNSET} means every one of them falls back to the platform
 * default — the same shape {@link AgentVoiceConfig#UNSET} already established. Shape-validated
 * only (ranges, non-blank), same as {@link AgentVoiceConfig}: no field here has been wired to
 * change the actual runtime call yet except where each enum's own javadoc says otherwise.
 *
 * @param welcomeMessage           what the agent says first, when {@code whoSpeaksFirst} is
 *                                 {@link WhoSpeaksFirst#AGENT} or unset (agent-first is the
 *                                 platform default)
 * @param whoSpeaksFirst           see {@link WhoSpeaksFirst}
 * @param pauseBeforeSpeakingMs    milliseconds to wait after the call connects (or after the
 *                                 caller's turn ends) before the agent speaks; 0–10000
 * @param interruptionSensitivity how readily the agent yields the floor when the caller talks
 *                                over it, 0 (least sensitive) to 2 (most); mirrors the coarse
 *                                three-step scale a builder actually needs, not a raw ms threshold
 * @param reminderIntervalSeconds how long the agent waits in silence before prompting again;
 *                                paired with {@code reminderCount}
 * @param reminderCount           how many times the agent re-prompts before giving up; 0–10
 * @param voicemailDetectionEnabled whether the agent should detect voicemail and hang up rather
 *                                than leaving a message to an answering machine
 * @param ivrHangupEnabled        whether the agent should hang up on detecting it has reached
 *                                another automated system rather than a person
 * @param dataRetentionPolicy     see {@link DataRetentionPolicy}
 * @param piiHandling             see {@link PiiHandling}
 */
public record AgentBehaviorConfig(
        String welcomeMessage,
        WhoSpeaksFirst whoSpeaksFirst,
        Integer pauseBeforeSpeakingMs,
        Integer interruptionSensitivity,
        Integer reminderIntervalSeconds,
        Integer reminderCount,
        Boolean voicemailDetectionEnabled,
        Boolean ivrHangupEnabled,
        DataRetentionPolicy dataRetentionPolicy,
        PiiHandling piiHandling
) {

    public static final AgentBehaviorConfig UNSET =
            new AgentBehaviorConfig(null, null, null, null, null, null, null, null, null, null);

    public AgentBehaviorConfig {
        welcomeMessage = blankToNull(welcomeMessage);
        if (welcomeMessage != null && welcomeMessage.length() > 2000) {
            throw new IllegalArgumentException("welcomeMessage must be at most 2000 characters.");
        }
        if (pauseBeforeSpeakingMs != null && (pauseBeforeSpeakingMs < 0 || pauseBeforeSpeakingMs > 10_000)) {
            throw new IllegalArgumentException("pauseBeforeSpeakingMs must be between 0 and 10000.");
        }
        if (interruptionSensitivity != null && (interruptionSensitivity < 0 || interruptionSensitivity > 2)) {
            throw new IllegalArgumentException("interruptionSensitivity must be between 0 and 2.");
        }
        if (reminderIntervalSeconds != null && (reminderIntervalSeconds < 1 || reminderIntervalSeconds > 300)) {
            throw new IllegalArgumentException("reminderIntervalSeconds must be between 1 and 300.");
        }
        if (reminderCount != null && (reminderCount < 0 || reminderCount > 10)) {
            throw new IllegalArgumentException("reminderCount must be between 0 and 10.");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
